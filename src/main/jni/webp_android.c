#include <jni.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>

#include "webp/decode.h"

JNIEXPORT jintArray JNICALL
Java_id_neotica_imageloader_decode_WebPDecoder_nativeGetInfo(
        JNIEnv* env, jclass clazz, jbyteArray dataArray) {
    (void) clazz;
    if (dataArray == NULL) {
        return NULL;
    }
    jsize dataSize = (*env)->GetArrayLength(env, dataArray);
    if (dataSize <= 0) {
        return NULL;
    }
    jbyte* data = (*env)->GetByteArrayElements(env, dataArray, NULL);
    if (data == NULL) {
        return NULL;
    }

    int width = 0;
    int height = 0;
    jintArray result = NULL;
    if (WebPGetInfo((const uint8_t*) data, (size_t) dataSize, &width, &height)) {
        jint dims[2];
        dims[0] = (jint) width;
        dims[1] = (jint) height;
        result = (*env)->NewIntArray(env, 2);
        if (result != NULL) {
            (*env)->SetIntArrayRegion(env, result, 0, 2, dims);
        }
    }

    (*env)->ReleaseByteArrayElements(env, dataArray, data, JNI_ABORT);
    return result;
}

JNIEXPORT jintArray JNICALL
Java_id_neotica_imageloader_decode_WebPDecoder_nativeDecodeArgb(
        JNIEnv* env, jclass clazz, jbyteArray dataArray,
        jint targetWidth, jint targetHeight) {
    (void) clazz;
    if (dataArray == NULL || targetWidth <= 0 || targetHeight <= 0) {
        return NULL;
    }
    jsize dataSize = (*env)->GetArrayLength(env, dataArray);
    if (dataSize <= 0) {
        return NULL;
    }
    jbyte* data = (*env)->GetByteArrayElements(env, dataArray, NULL);
    if (data == NULL) {
        return NULL;
    }

    jintArray result = NULL;
    WebPDecoderConfig config;
    if (WebPInitDecoderConfig(&config)) {
        config.output.colorspace = MODE_BGRA;
        config.options.use_scaling = 1;
        config.options.scaled_width = (int) targetWidth;
        config.options.scaled_height = (int) targetHeight;

        VP8StatusCode status = WebPDecode((const uint8_t*) data, (size_t) dataSize, &config);
        if (status == VP8_STATUS_OK
                && config.output.width == (int) targetWidth
                && config.output.height == (int) targetHeight
                && config.output.u.RGBA.rgba != NULL) {
            const int width = config.output.width;
            const int height = config.output.height;
            const int stride = config.output.u.RGBA.stride;
            const size_t rowBytes = (size_t) width * 4;
            jintArray pixels = (*env)->NewIntArray(env, width * height);
            if (pixels != NULL) {
                void* dst = (*env)->GetPrimitiveArrayCritical(env, pixels, NULL);
                if (dst != NULL) {
                    const uint8_t* src = config.output.u.RGBA.rgba;
                    jint* out = (jint*) dst;
                    int y;
                    for (y = 0; y < height; y++) {
                        memcpy(out + (size_t) y * (size_t) width,
                               src + (size_t) y * (size_t) stride,
                               rowBytes);
                    }
                    (*env)->ReleasePrimitiveArrayCritical(env, pixels, dst, 0);
                    result = pixels;
                }
            }
        }
        WebPFreeDecBuffer(&config.output);
    }

    (*env)->ReleaseByteArrayElements(env, dataArray, data, JNI_ABORT);
    return result;
}
