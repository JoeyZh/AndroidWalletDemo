#include <jni.h>
#include <string>
#include <vector>
#include <cmath>

extern "C" {

// ==================== 基本数据类型 ====================

/**
 * 两个整数相加
 * @param env JNI 环境指针
 * @param thiz 当前对象引用
 * @param a 第一个整数
 * @param b 第二个整数
 * @return 两数之和
 */
JNIEXPORT jint JNICALL
Java_com_joeyzh_android_walletdemo_jni_JniDemoActivity_add(
        JNIEnv *env,
        jobject /* thiz */,
        jint a,
        jint b) {
    return a + b;
}

/**
 * 两个浮点数相乘
 * @param env JNI 环境指针
 * @param thiz 当前对象引用
 * @param a 第一个浮点数
 * @param b 第二个浮点数
 * @return 两数之积
 */
JNIEXPORT jdouble JNICALL
Java_com_joeyzh_android_walletdemo_jni_JniDemoActivity_multiplyDouble(
        JNIEnv *env,
        jobject /* thiz */,
        jdouble a,
        jdouble b) {
    return a * b;
}

/**
 * 计算圆的面积
 * @param env JNI 环境指针
 * @param thiz 当前对象引用
 * @param radius 圆的半径
 * @return 圆的面积
 */
JNIEXPORT jdouble JNICALL
Java_com_joeyzh_android_walletdemo_jni_JniDemoActivity_calculateCircleArea(
        JNIEnv *env,
        jobject /* thiz */,
        jdouble radius) {
    return M_PI * radius * radius;
}

/**
 * 判断一个数是否为质数
 * @param env JNI 环境指针
 * @param thiz 当前对象引用
 * @param number 待判断的数字
 * @return 如果是质数返回 true，否则返回 false
 */
JNIEXPORT jboolean JNICALL
Java_com_joeyzh_android_walletdemo_jni_JniDemoActivity_isPrime(
        JNIEnv *env,
        jobject /* thiz */,
        jint number) {
    if (number <= 1) {
        return JNI_FALSE;
    }
    if (number <= 3) {
        return JNI_TRUE;
    }
    if (number % 2 == 0 || number % 3 == 0) {
        return JNI_FALSE;
    }
    for (int i = 5; i * i <= number; i += 6) {
        if (number % i == 0 || number % (i + 2) == 0) {
            return JNI_FALSE;
        }
    }
    return JNI_TRUE;
}

// ==================== 字符串处理 ====================

/**
 * 返回问候语
 * @param env JNI 环境指针
 * @param thiz 当前对象引用
 * @param name 名字
 * @return 问候语字符串 "Hello, {name}!"
 */
JNIEXPORT jstring JNICALL
Java_com_joeyzh_android_walletdemo_jni_JniDemoActivity_hello(
        JNIEnv *env,
        jobject /* thiz */,
        jstring name) {
    const char *name_str = env->GetStringUTFChars(name, nullptr);
    std::string greeting = "Hello, " + std::string(name_str) + "!";
    env->ReleaseStringUTFChars(name, name_str);
    return env->NewStringUTF(greeting.c_str());
}

/**
 * 反转字符串
 * @param env JNI 环境指针
 * @param thiz 当前对象引用
 * @param input 输入字符串
 * @return 反转后的字符串
 */
JNIEXPORT jstring JNICALL
Java_com_joeyzh_android_walletdemo_jni_JniDemoActivity_reverseString(
        JNIEnv *env,
        jobject /* thiz */,
        jstring input) {
    const char *input_str = env->GetStringUTFChars(input, nullptr);
    std::string str(input_str);
    env->ReleaseStringUTFChars(input, input_str);

    std::string reversed(str.rbegin(), str.rend());
    return env->NewStringUTF(reversed.c_str());
}

/**
 * 字符串转大写
 * @param env JNI 环境指针
 * @param thiz 当前对象引用
 * @param input 输入字符串
 * @return 大写后的字符串
 */
JNIEXPORT jstring JNICALL
Java_com_joeyzh_android_walletdemo_jni_JniDemoActivity_toUpperCase(
        JNIEnv *env,
        jobject /* thiz */,
        jstring input) {
    const char *input_str = env->GetStringUTFChars(input, nullptr);
    std::string str(input_str);
    env->ReleaseStringUTFChars(input, input_str);

    for (char &c : str) {
        c = toupper(c);
    }
    return env->NewStringUTF(str.c_str());
}

// ==================== 数组处理 ====================

/**
 * 数组每个元素乘以因子
 * @param env JNI 环境指针
 * @param thiz 当前对象引用
 * @param array 输入数组
 * @param factor 乘数因子
 * @return 处理后的新数组
 */
JNIEXPORT jintArray JNICALL
Java_com_joeyzh_android_walletdemo_jni_JniDemoActivity_multiplyArray(
        JNIEnv *env,
        jobject /* thiz */,
        jintArray array,
        jint factor) {
    jsize length = env->GetArrayLength(array);
    jint *elements = env->GetIntArrayElements(array, nullptr);

    jintArray result = env->NewIntArray(length);
    jint *result_elements = new jint[length];

    for (jsize i = 0; i < length; i++) {
        result_elements[i] = elements[i] * factor;
    }

    env->SetIntArrayRegion(result, 0, length, result_elements);

    env->ReleaseIntArrayElements(array, elements, JNI_ABORT);
    delete[] result_elements;

    return result;
}

/**
 * 计算数组的和
 * @param env JNI 环境指针
 * @param thiz 当前对象引用
 * @param array 输入数组
 * @return 数组元素的和
 */
JNIEXPORT jint JNICALL
Java_com_joeyzh_android_walletdemo_jni_JniDemoActivity_sumArray(
        JNIEnv *env,
        jobject /* thiz */,
        jintArray array) {
    jsize length = env->GetArrayLength(array);
    jint *elements = env->GetIntArrayElements(array, nullptr);

    jint sum = 0;
    for (jsize i = 0; i < length; i++) {
        sum += elements[i];
    }

    env->ReleaseIntArrayElements(array, elements, JNI_ABORT);
    return sum;
}

/**
 * 对数组进行排序（冒泡排序）
 * @param env JNI 环境指针
 * @param thiz 当前对象引用
 * @param array 输入数组
 * @return 排序后的新数组
 */
JNIEXPORT jintArray JNICALL
Java_com_joeyzh_android_walletdemo_jni_JniDemoActivity_sortArray(
        JNIEnv *env,
        jobject /* thiz */,
        jintArray array) {
    jsize length = env->GetArrayLength(array);
    jint *elements = env->GetIntArrayElements(array, nullptr);

    jintArray result = env->NewIntArray(length);
    jint *result_elements = new jint[length];

    for (jsize i = 0; i < length; i++) {
        result_elements[i] = elements[i];
    }

    // 冒泡排序
    for (jsize i = 0; i < length - 1; i++) {
        for (jsize j = 0; j < length - i - 1; j++) {
            if (result_elements[j] > result_elements[j + 1]) {
                jint temp = result_elements[j];
                result_elements[j] = result_elements[j + 1];
                result_elements[j + 1] = temp;
            }
        }
    }

    env->SetIntArrayRegion(result, 0, length, result_elements);

    env->ReleaseIntArrayElements(array, elements, JNI_ABORT);
    delete[] result_elements;

    return result;
}

// ==================== 布尔和字符 ====================

/**
 * 判断一个字符是否为元音字母
 * @param env JNI 环境指针
 * @param thiz 当前对象引用
 * @param c 字符
 * @return 如果是元音字母返回 true，否则返回 false
 */
JNIEXPORT jboolean JNICALL
Java_com_joeyzh_android_walletdemo_jni_JniDemoActivity_isVowel(
        JNIEnv *env,
        jobject /* thiz */,
        jchar c) {
    jchar lower = tolower(c);
    return (lower == 'a' || lower == 'e' || lower == 'i' ||
            lower == 'o' || lower == 'u') ? JNI_TRUE : JNI_FALSE;
}

/**
 * 获取两个数中的最大值
 * @param env JNI 环境指针
 * @param thiz 当前对象引用
 * @param a 第一个数
 * @param b 第二个数
 * @return 较大的数
 */
JNIEXPORT jint JNICALL
Java_com_joeyzh_android_walletdemo_jni_JniDemoActivity_maxOfTwo(
        JNIEnv *env,
        jobject /* thiz */,
        jint a,
        jint b) {
    return (a > b) ? a : b;
}

/**
 * 计算阶乘
 * @param env JNI 环境指针
 * @param thiz 当前对象引用
 * @param n 输入数字
 * @return n 的阶乘
 */
JNIEXPORT jlong JNICALL
Java_com_joeyzh_android_walletdemo_jni_JniDemoActivity_factorial(
        JNIEnv *env,
        jobject /* thiz */,
        jint n) {
    if (n <= 1) {
        return 1;
    }
    jlong result = 1;
    for (jint i = 2; i <= n; i++) {
        result *= i;
    }
    return result;
}

} // extern "C"
