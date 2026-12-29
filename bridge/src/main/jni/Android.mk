LOCAL_PATH := $(call my-dir)
include $(CLEAR_VARS)
LOCAL_MODULE := pojavexec
LOCAL_LDLIBS := -ldl -llog -landroid
LOCAL_LDFLAGS := -Wl,-z,common-page-size=16384 -Wl,-z,max-page-size=16384
LOCAL_SRC_FILES := jre_launcher.c utils.c input_bridge_v3.c egl_bridge.c environ/environ.c ctxbridges/egl_loader.c ctxbridges/gl_bridge.c loader.c
include $(BUILD_SHARED_LIBRARY)
