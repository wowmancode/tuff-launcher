#include <dlfcn.h>
#include "ctxbridges/loader_dlopen.h"

void *loader_dlopen(char *primary, char *fallback, int flags) {
    if (!primary) return dlopen(fallback, flags);
    return dlopen(primary, flags);
}
