#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <sys/utsname.h>
#include <sys/system_properties.h>
#include "krnlroot.h"

static void usage(const char *p) {
    printf("Usage: %s [--probe] [--ko <path>] [--shell] [--version] [--help]\n", p);
}

int krnl_detect_target(krnl_target_t *t) {
    memset(t, 0, sizeof(*t));
    t->cred_cap_offset = DEFAULT_CRED_CAP_OFF;
    t->selinux_enforcing_off = 0;
    t->full_cap_mask = 0x000001ffffffffffULL;

    struct utsname uts;
    if (uname(&uts) == 0) {
        snprintf(t->kernel_release, sizeof(t->kernel_release), "%s", uts.release);
    }
    __system_property_get("ro.product.device", t->device_codename);
    __system_property_get("ro.product.model", t->product_model);
    __system_property_get("ro.build.version.security_patch", t->security_patch);

    if (strlen(t->device_codename) == 0) {
        snprintf(t->device_codename, sizeof(t->device_codename), "unknown");
    }

    if (strncmp(t->kernel_release, "5.4.", 4) == 0) {
        snprintf(t->kmi_version, sizeof(t->kmi_version), "android11-5.4");
        t->full_cap_mask = 0x0000003fffffffffULL;
    } else if (strncmp(t->kernel_release, "5.10.", 5) == 0) {
        snprintf(t->kmi_version, sizeof(t->kmi_version), "android12-5.10");
    } else if (strncmp(t->kernel_release, "5.15.", 5) == 0) {
        snprintf(t->kmi_version, sizeof(t->kmi_version), "android13-5.15");
    } else if (strncmp(t->kernel_release, "6.1.", 4) == 0) {
        snprintf(t->kmi_version, sizeof(t->kmi_version), "android14-6.1");
    } else if (strncmp(t->kernel_release, "6.6.", 4) == 0) {
        snprintf(t->kmi_version, sizeof(t->kmi_version), "android15-6.6");
    } else if (strncmp(t->kernel_release, "6.12.", 5) == 0) {
        snprintf(t->kmi_version, sizeof(t->kmi_version), "android16-6.12");
    } else {
        snprintf(t->kmi_version, sizeof(t->kmi_version), "generic-gki");
    }
    return 0;
}

int main(int argc, char **argv) {
    const char *ko = NULL;
    bool shell = false, probe = false;

    for (int i = 1; i < argc; i++) {
        const char *arg = *(argv + i);
        if (strcmp(arg, "--help") == 0 || strcmp(arg, "-h") == 0) {
            usage(*argv);
            return 0;
        } else if (strcmp(arg, "--probe") == 0) {
            probe = true;
        } else if (strcmp(arg, "--shell") == 0) {
            shell = true;
        } else if (strcmp(arg, "--version") == 0) {
            printf("krnlroot v%s (%s)\n", KRNLROOT_VERSION, KRNL_ARCH_LIB);
            return 0;
        } else if (strcmp(arg, "--ko") == 0 && i + 1 < argc) {
            i++;
            ko = *(argv + i);
        } else {
            usage(*argv);
            return 1;
        }
    }

    krnl_target_t t;
    krnl_detect_target(&t);
    printf("krnlroot v%s | %s (%s) | patch=%s | kmi=%s\n",
           KRNLROOT_VERSION, t.device_codename, t.product_model,
           t.security_patch, t.kmi_version);

    if (probe) return 0;
    krnl_rw_ops_t rw = {0};
    return krnl_elevate_and_handoff(&t, &rw, ko, shell);
}
