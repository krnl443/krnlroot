CC ?= clang
CFLAGS := -O2 -Wall -Wextra -Werror -fPIE -Iinclude
LDFLAGS := -pie
SRCS := src/main.c src/guard.c src/handoff.c
OUT ?= out/krnlroot-arm64

all: $(OUT)

$(OUT): $(SRCS)
	@mkdir -p out
	$(CC) $(CFLAGS) $(SRCS) -o $(OUT) $(LDFLAGS)

clean:
	rm -rf out/*
