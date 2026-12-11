#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <fcntl.h>
#include "krnlroot.h"

static const char *active_lock_path(void) {
    if (access("/data/local/tmp", W_OK) == 0) {
        return GUARD_LOCK_PATH;
    }
    return ".krnlroot_armed";
}

static long get_mem_available_kb(void) {
    FILE *fp = fopen("/proc/meminfo", "r");
    if (!fp) return -1;
    char line[128];
    long avail = -1;
    while (fgets(line, sizeof(line), fp) != NULL) {
        if (sscanf(line, "MemAvailable: %ld kB", &avail) == 1) break;
    }
    fclose(fp);
    return avail;
}

int krnl_guard_preflight(bool force) {
    const char *lock = active_lock_path();
    if (access(lock, F_OK) == 0 && !force) {
        fprintf(stderr, "[!] PANIC-GUARD TRIPPED: Previous run did not disarm (%s).\n", lock);
        fprintf(stderr, "[!] Aborting to prevent crash loop. Pass --force to override.\n");
        return -1;
    }
    long avail_kb = get_mem_available_kb();
    if (avail_kb > 0 && avail_kb < 256000L) {
        fprintf(stderr, "[!] PANIC-GUARD TRIPPED: Low MemAvailable (%ld MB < 250 MB).\n",
                avail_kb / 1024L);
        return -1;
    }
    int fd = open(lock, O_CREAT | O_WRONLY | O_TRUNC, 0600);
    if (fd >= 0) {
        (void)write(fd, "armed\n", 6);
        close(fd);
    }
    return 0;
}

void krnl_guard_disarm(void) {
    (void)unlink(GUARD_LOCK_PATH);
    (void)unlink(".krnlroot_armed");
}

int krnl_guard_verify_cred(const krnl_target_t *t, const krnl_rw_ops_t *rw) {
    if (!rw || !rw->kread || !IS_VALID_KADDR(t->current_cred_addr)) {
        fprintf(stderr, "[!] PANIC-GUARD: Invalid cred address 0x%llx\n",
                (unsigned long long)t->current_cred_addr);
        return -1;
    }
    uint32_t hdr[3] = {0};
    if (rw->kread(t->current_cred_addr, hdr, sizeof(hdr)) != 0) {
        fprintf(stderr, "[!] PANIC-GUARD: kread failed on cred struct\n");
        return -1;
    }
    uint32_t usage = hdr[0];
    uint32_t k_uid = hdr[1];
    uint32_t k_gid = hdr[2];
    if (usage == 0 || usage > 2000 || k_uid != (uint32_t)getuid() || k_gid != (uint32_t)getgid()) {
        fprintf(stderr, "[!] PANIC-GUARD ABORT: cred mismatch (usage=%u uid=%u/%u gid=%u/%u)\n",
                usage, k_uid, (uint32_t)getuid(), k_gid, (uint32_t)getgid());
        return -1;
    }
    return 0;
}

int krnl_guard_verify_selinux(const krnl_target_t *t, const krnl_rw_ops_t *rw) {
    if (!rw || !rw->kread || !IS_VALID_KADDR(t->selinux_state_addr)) {
        fprintf(stderr, "[!] PANIC-GUARD: Invalid selinux_state address 0x%llx\n",
                (unsigned long long)t->selinux_state_addr);
        return -1;
    }
    uint8_t state_bytes[4] = {0};
    if (rw->kread(t->selinux_state_addr, state_bytes, sizeof(state_bytes)) != 0) {
        fprintf(stderr, "[!] PANIC-GUARD: kread failed on selinux_state\n");
        return -1;
    }
    uint8_t enf = *(state_bytes + t->selinux_enforcing_off);
    if (enf > 1) {
        fprintf(stderr, "[!] PANIC-GUARD ABORT: unexpected selinux enforcing byte=0x%02x\n", enf);
        return -1;
    }
    return 0;
}
