# JNI Demo 说明

## 功能概述

本模块演示了 Android JNI (Java Native Interface) 的基本使用方法，包括：
- 基本数据类型（int, double, boolean）
- 字符串处理
- 数组操作
- CMake 构建配置

## 文件结构

```
app/src/main/
├── cpp/
│   ├── CMakeLists.txt          # CMake 构建脚本
│   └── native-lib.cpp          # C++ 源码（JNI 实现）
└── java/com/joeyzh/android/walletdemo/jni/
    └── JniDemoActivity.kt      # JNI Demo Activity
```

## 配置步骤

### 1. build.gradle.kts 配置

```kotlin
android {
    ndkVersion = "26.1.10909125"

    defaultConfig {
        ndk {
            abiFilters += listOf("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
}
```

### 2. CMakeLists.txt

```cmake
cmake_minimum_required(VERSION 3.22.1)
project("walletdemo-jni")
set(CMAKE_CXX_STANDARD 17)

add_library(native-lib SHARED native-lib.cpp)

find_library(log-lib android)
target_link_libraries(native-lib ${log-lib})
```

### 3. Kotlin 中加载 Native 库

```kotlin
companion object {
    init {
        System.loadLibrary("native-lib")
    }
}
```

## Native 方法列表

| 方法名 | 参数 | 返回值 | 功能 |
|--------|------|--------|------|
| `add` | Int, Int | Int | 两数相加 |
| `multiplyDouble` | Double, Double | Double | 浮点数相乘 |
| `calculateCircleArea` | Double | Double | 计算圆面积 (πr²) |
| `isPrime` | Int | Boolean | 判断质数 |
| `hello` | String | String | 返回问候语 |
| `reverseString` | String | String | 反转字符串 |
| `toUpperCase` | String | String | 转大写 |
| `multiplyArray` | IntArray, Int | IntArray | 数组元素乘因子 |
| `sumArray` | IntArray | Int | 数组求和 |
| `sortArray` | IntArray | IntArray | 数组排序（冒泡） |
| `isVowel` | Char | Boolean | 判断元音字母 |
| `maxOfTwo` | Int, Int | Int | 取两数最大值 |
| `factorial` | Int | Long | 计算阶乘 |

## JNI 方法命名规则

JNI 方法命名格式：`Java_包路径_类名_方法名`

- 包路径中的 `.` 替换为 `_`
- 示例：
  - Kotlin: `com.joeyzh.android.walletdemo.jni.JniDemoActivity.add()`
  - C++: `Java_com_joeyzh_android_walletdemo_jni_JniDemoActivity_add()`

## JNI 数据类型映射

| Java/Kotlin | C/C++ (JNI) | 描述 |
|-------------|-------------|------|
| int | jint | 32 位整数 |
| double | jdouble | 64 位浮点数 |
| boolean | jboolean | 布尔值 (JNI_TRUE/JNI_FALSE) |
| char | jchar | 16 位 Unicode 字符 |
| long | jlong | 64 位整数 |
| String | jstring | 字符串 |
| int[] | jintArray | 整数数组 |
| Object | jobject | 对象引用 |

## 使用示例

### 基本数据类型

```kotlin
val result = add(10, 20)
// C++ 返回：30

val area = calculateCircleArea(5.0)
// C++ 返回：78.539816...

val isPrime = isPrime(17)
// C++ 返回：true
```

### 字符串处理

```kotlin
val greeting = hello("Android")
// 返回："Hello, Android!"

val reversed = reverseString("Hello JNI")
// 返回："IJC olleH"

val upper = toUpperCase("hello world")
// 返回："HELLO WORLD"
```

### 数组操作

```kotlin
val array = intArrayOf(1, 2, 3, 4, 5)

// 数组乘以因子
val multiplied = multiplyArray(array, 2)
// 返回：[2, 4, 6, 8, 10]

// 数组求和
val sum = sumArray(array)
// 返回：15

// 数组排序
val sorted = sortArray(intArrayOf(5, 2, 8, 1, 9))
// 返回：[1, 2, 5, 8, 9]
```

## 注意事项

1. **内存管理**：使用 `GetStringUTFChars` 后必须调用 `ReleaseStringUTFChars` 释放内存
2. **数组操作**：使用 `GetArrayElements` 后需调用 `ReleaseIntArrayElements`
3. **布尔类型**：C++ 中使用 `JNI_TRUE` 和 `JNI_FALSE`
4. **ABI 兼容**：配置多种 ABI 以支持不同设备
5. **字符串编码**：JNI 字符串默认使用 UTF-8 编码

## 编译说明

执行以下命令编译项目：

```bash
./gradlew assembleDebug
```

编译成功后，会在以下目录生成 .so 库文件：
```
app/build/intermediates/merged_native_libs/debug/mergeDebugNativeLibs/out/lib/
├── arm64-v8a/
├── armeabi-v7a/
├── x86/
└── x86_64/
```

---

## JNI 开发完整流程

### 方式一：手动声明 + 实现（推荐，简单项目）

**步骤 1**: 在 Kotlin/Java 中声明 native 方法

```kotlin
class JniDemoActivity : AppCompatActivity() {
    private external fun add(a: Int, b: Int): Int

    companion object {
        init {
            System.loadLibrary("native-lib")
        }
    }
}
```

**步骤 2**: 手动在 C++ 文件中实现（根据命名规范）

```cpp
#include <jni.h>

extern "C" {

JNIEXPORT jint JNICALL
Java_com_joeyzh_android_walletdemo_jni_JniDemoActivity_add(
        JNIEnv *env,
        jobject thiz,
        jint a,
        jint b) {
    return a + b;
}

} // extern "C"
```

**步骤 3**: 编译运行

```bash
./gradlew assembleDebug
```

---

### 方式二：生成头文件 + 实现（适合大型项目）

**步骤 1**: 在 Kotlin/Java 中声明 native 方法

```kotlin
class JniDemoActivity : AppCompatActivity() {
    private external fun add(a: Int, b: Int): Int
    private external fun hello(name: String): String

    companion object {
        init {
            System.loadLibrary("native-lib")
        }
    }
}
```

**步骤 2**: 编译 Kotlin/Java 代码

```bash
./gradlew compileDebugKotlin
```

**步骤 3**: 生成 JNI 头文件

```bash
# 使用 Gradle 任务（推荐）
./gradlew generateJniHeaders

# 或手动使用 javac -h（JDK 10+ 不再支持 javah）
javac -h src/main/cpp \
  -cp app/build/tmp/kotlin-classes/debug \
  app/build/tmp/kotlin-classes/debug/com/joeyzh/android/walletdemo/jni/JniDemoActivity.class
```

**步骤 4**: 查看生成的头文件

```c
/* com_joeyzh_android_walletdemo_jni_JniDemoActivity.h */
#include <jni.h>

JNIEXPORT jint JNICALL
Java_com_joeyzh_android_walletdemo_jni_JniDemoActivity_add
  (JNIEnv *, jobject, jint, jint);

JNIEXPORT jstring JNICALL
Java_com_joeyzh_android_walletdemo_jni_JniDemoActivity_hello
  (JNIEnv *, jobject, jstring);
```

**步骤 5**: 在 C++ 文件中包含头文件并实现

```cpp
#include <jni.h>
#include "com_joeyzh_android_walletdemo_jni_JniDemoActivity.h"

extern "C" {

JNIEXPORT jint JNICALL
Java_com_joeyzh_android_walletdemo_jni_JniDemoActivity_add(
        JNIEnv *env,
        jobject thiz,
        jint a,
        jint b) {
    return a + b;
}

JNIEXPORT jstring JNICALL
Java_com_joeyzh_android_walletdemo_jni_JniDemoActivity_hello(
        JNIEnv *env,
        jobject thiz,
        jstring name) {
    const char *name_str = env->GetStringUTFChars(name, nullptr);
    std::string greeting = "Hello, " + std::string(name_str);
    env->ReleaseStringUTFChars(name, name_str);
    return env->NewStringUTF(greeting.c_str());
}

} // extern "C"
```

**步骤 6**: 编译运行

```bash
./gradlew assembleDebug
```

---

### 方式对比

| 方式 | 优点 | 缺点 | 适用场景 |
|------|------|------|----------|
| 手动声明 | 简单直接，无需额外步骤 | 容易写错函数签名 | 小型项目，方法较少 |
| 生成头文件 | 自动检查函数签名，不易出错 | 需要额外生成步骤 | 大型项目，方法较多 |

---

## 常见问题

### 1. UnsatisfiedLinkError: Native method not found

**原因**：C++ 函数名与 Kotlin/Java 中的声明不匹配

**解决**：检查 JNI 命名规范：`Java_包名_类名_方法名`

### 2. 头文件找不到

**原因**：CMakeLists.txt 中未包含头文件路径

**解决**：
```cmake
include_directories(${CMAKE_SOURCE_DIR})
```

### 3. 字符串乱码

**原因**：编码问题

**解决**：使用 `GetStringUTFChars` 和 `NewStringUTF` 处理字符串

---

## 参考资料

- [JNI 官方文档](https://docs.oracle.com/javase/8/docs/technotes/guides/jni/)
- [Android NDK 文档](https://developer.android.com/ndk)
- [CMake 文档](https://cmake.org/cmake/help/latest/)
