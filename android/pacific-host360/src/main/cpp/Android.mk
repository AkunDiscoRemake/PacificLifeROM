LOCAL_PATH := $(call my-dir)

# libvrapi.so is the loader pulled from the device (see tools/host360/build-native.ps1); only used to link.
include $(CLEAR_VARS)
LOCAL_MODULE := vrapi
LOCAL_SRC_FILES := $(PACIFIC_VRAPI_LIB)/libvrapi.so
include $(PREBUILT_SHARED_LIBRARY)

include $(CLEAR_VARS)
LOCAL_MODULE := pacific360
LOCAL_SRC_FILES := host360.cpp
LOCAL_C_INCLUDES := $(PACIFIC_VRAPI_INC)
LOCAL_CFLAGS := -std=c++14 -Wall -Wno-unused-function -DANDROID
LOCAL_LDLIBS := -llog -landroid -lEGL -lGLESv3 -ljnigraphics
LOCAL_SHARED_LIBRARIES := vrapi
LOCAL_STATIC_LIBRARIES := android_native_app_glue
include $(BUILD_SHARED_LIBRARY)

$(call import-module,android/native_app_glue)
