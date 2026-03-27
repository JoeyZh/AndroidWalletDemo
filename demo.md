# Android Camera2 API Demo 文档

## 项目概述

本项目是基于 Camera2 API (通过 CameraX) 实现的 Android Demo 集合，包含拍照、录像、录音等功能模块。

### 功能列表

1. **拍照 Demo** - 使用 Camera2 API 实现拍照功能
2. **录像 Demo** - 使用 Camera2 API 实现视频录制功能
3. **录音 Demo** - 使用 MediaRecorder 实现音频录制功能
4. **媒体预览 Demo** - 照片/视频/音频文件浏览和播放
5. **GB28181 直播** - SIP 会话发起 + RTP 流传输
6. **JNI Demo** - JNI 基础功能演示（数据类型、字符串、数组）

---

## 模块详解

### 1. 拍照 Demo

#### 文件结构
```
app/src/main/java/com/joeyzh/android/walletdemo/camera/
├── CameraManager.kt      # 相机管理类（核心）
└── CameraActivity.kt     # 相机预览 Activity
```

#### 核心流程

**1.1 相机初始化**
```kotlin
// CameraManager.kt
fun initCameraProvider(callback: (ProcessCameraProvider) -> Unit) {
    ProcessCameraProvider.getInstance(context).also { future ->
        future.addListener({
            cameraProvider = future.get()
            callback(cameraProvider!!)
        }, executor)
    }
}
```

**1.2 绑定预览**
```kotlin
fun bindPreviewWithCapture(previewView: PreviewView) {
    preview = Preview.Builder().build().also {
        it.setSurfaceProvider(previewView.surfaceProvider)
    }

    imageCapture = ImageCapture.Builder()
        .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
        .build()

    camera = cameraProvider.bindToLifecycle(
        context as LifecycleOwner,
        CameraSelector.DEFAULT_BACK_CAMERA,
        preview,
        imageCapture
    )
}
```

**1.3 拍照**
```kotlin
fun takePhoto(saveDirectory: File, photoCallback: PhotoCallback) {
    val photoFile = createImageFile(saveDirectory)
    val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

    imageCapture?.takePicture(outputOptions, executor,
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: OutputFileResults) {
                // 拍照成功
                val bitmap = decodeAndRotateBitmap(photoFile, output.savedUri)
                photoCallback.onSuccess(photoFile, bitmap)
            }
            override fun onError(exception: ImageCaptureException) {
                // 拍照失败
                photoCallback.onError(exception)
            }
        }
    )
}
```

#### 关键功能
- **手动对焦**: 使用 `SurfaceOrientedMeteringPointFactory` 创建对焦点
- **闪光灯控制**: 支持 AUTO/ON/OFF 三种模式
- **缩放控制**: 支持数字变焦
- **图片旋转校正**: 根据传感器角度自动校正图片方向

---

### 2. 录像 Demo

#### 文件结构
```
app/src/main/java/com/joeyzh/android/walletdemo/record/
├── VideoRecorder.kt      # 录像管理类（核心）
└── RecordActivity.kt     # 录像 Activity
```

#### 核心流程

**2.1 准备录制**
```kotlin
fun prepareRecording() {
    val recorder = Recorder.Builder()
        .setQualitySelector(QualitySelector.from(Quality.HD))
        .build()

    videoCapture = VideoCapture.withOutput(recorder)

    camera = cameraProvider.bindToLifecycle(
        context as LifecycleOwner,
        CameraSelector.DEFAULT_BACK_CAMERA,
        preview,
        videoCapture
    )
}
```

**2.2 开始录制**
```kotlin
fun startRecording(saveDirectory: File) {
    val videoFile = createVideoFile(saveDirectory)
    val outputOptions = FileOutputOptions.Builder(videoFile).build()

    recording = videoCapture.output
        .prepareRecording(context, outputOptions)
        .withAudioEnabled()  // 启用音频
        .start(executor) { event ->
            when (event) {
                is VideoRecordEvent.Start -> { /* 录制开始 */ }
                is VideoRecordEvent.Finalize -> { /* 录制完成 */ }
            }
        }
}
```

#### 关键功能
- **高清录制**: 支持 HD 质量录制
- **音频录制**: 同时录制环境声音
- **暂停/恢复**: 支持录制暂停功能 (API 24+)

---

### 3. 录音 Demo

#### 文件结构
```
app/src/main/java/com/joeyzh/android/walletdemo/audio/
├── AudioRecorder.kt          # 录音管理类（核心）
└── AudioRecordActivity.kt    # 录音 Activity
```

#### 核心流程

**3.1 配置 MediaRecorder**
```kotlin
fun prepareRecording(outputDirectory: File): Boolean {
    mediaRecorder = MediaRecorder()
    mediaRecorder?.apply {
        setAudioSource(MediaRecorder.AudioSource.MIC)
        setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        setAudioEncodingBitRate(128000)
        setAudioSamplingRate(44100)
        setOutputFile(outputFile.absolutePath)
        prepare()
    }
}
```

**3.2 开始/停止录音**
```kotlin
fun startRecording(): Boolean {
    mediaRecorder?.start()
    isRecording = true
}

fun stopRecording() {
    mediaRecorder?.apply {
        stop()
        reset()
    }
    release()
}
```

#### 关键功能
- **振幅监测**: 实时获取录音振幅 (`getMaxAmplitude()`)
- **AAC 编码**: 高质量音频编码
- **暂停/恢复**: API 24+ 支持

---

### 4. 媒体预览 Demo

#### 文件结构
```
app/src/main/java/com/joeyzh/android/walletdemo/preview/
├── MediaPreviewActivity.kt   # 媒体预览主页面
├── MediaListFragment.kt      # 媒体列表 Fragment
├── MediaFileAdapter.kt       # 媒体文件适配器
├── MediaFileManager.kt       # 媒体文件管理器
├── PhotoViewerActivity.kt    # 照片查看器
├── VideoPlayerActivity.kt    # 视频播放器
└── AudioPlayerActivity.kt    # 音频播放器
```

#### 核心功能
- **分类浏览**: 使用 TabLayout + ViewPager2 按类型（照片/视频/音频）分类显示
- **媒体播放**: 点击文件可查看详情（照片、视频、音频）
- **文件管理**: 支持删除操作

---

### 5. GB28181 直播 Demo

#### 文件结构
```
app/src/main/java/com/joeyzh/android/walletdemo/gb28181/
├── GB28181Activity.kt        # 直播 Activity
├── SipClient.kt              # SIP 客户端
└── RtpStreamHandler.kt       # RTP 流处理
```

#### 核心流程

**5.1 SIP 注册**
```kotlin
// 初始化 SIP
sipClient.init()

// 创建配置
val config = SipConfig(
    serverIp = "192.168.1.100",
    userId = "34020000002000000001",
    password = "123456",
    domain = "192.168.1.100"
)

// 注册到服务器
sipClient.register(config)
```

**5.2 发起 INVITE 会话**
```kotlin
// 获取本地 IP
val localIp = InetAddress.getLocalHost().hostAddress

// 构建 SDP 信息
val sdpInfo = sipClient.buildSdpInfo(localIp, 10000, 10002)

// 发送 INVITE 请求
sipClient.invite(config, targetId, sdpInfo)
```

**5.3 接收 RTP 流**
```kotlin
// 开始接收 RTP 流
rtpStreamHandler.startReceiving(10000)

// 设置 RTP 包接收监听
rtpStreamHandler.onRtpPacketReceived = { packet ->
    Log.d(TAG, "收到 RTP 包：seq=${packet.sequenceNumber}")
}
```

#### 注意事项
1. 此为简化实现，生产环境需使用专业 SIP 库（如 PJSIP）
2. GB28181 设备编码为 20 位
3. RTP 流默认为 PS 流封装

---

### 6. JNI Demo

#### 文件结构
```
app/src/main/
├── cpp/
│   ├── CMakeLists.txt          # CMake 构建脚本
│   └── native-lib.cpp          # C++ 源码（JNI 实现）
└── java/com/joeyzh/android/walletdemo/jni/
    └── JniDemoActivity.kt      # JNI Demo Activity
```

#### 核心流程

**6.1 NDK 环境配置**

在 `app/build.gradle.kts` 中配置：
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

**6.2 CMakeLists.txt 配置**
```cmake
cmake_minimum_required(VERSION 3.22.1)
project("walletdemo-jni")

set(CMAKE_CXX_STANDARD 17)

add_library(native-lib SHARED native-lib.cpp)

find_library(log-lib android)

target_link_libraries(native-lib ${log-lib})
```

**6.3 Native 方法实现示例**
```cpp
// 基本数据类型 - 加法
JNIEXPORT jint JNICALL
Java_com_joeyzh_android_walletdemo_jni_JniDemoActivity_add(
        JNIEnv *env,
        jobject thiz,
        jint a,
        jint b) {
    return a + b;
}

// 字符串处理 - 问候语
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

// 数组处理 - 数组乘以因子
JNIEXPORT jintArray JNICALL
Java_com_joeyzh_android_walletdemo_jni_JniDemoActivity_multiplyArray(
        JNIEnv *env,
        jobject thiz,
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
```

**6.4 Kotlin 中调用 Native 方法**
```kotlin
class JniDemoActivity : AppCompatActivity() {

    // 声明 native 方法
    private external fun add(a: Int, b: Int): Int
    private external fun hello(name: String): String
    private external fun multiplyArray(array: IntArray, factor: Int): IntArray

    companion object {
        // 加载 native 库
        init {
            System.loadLibrary("native-lib")
        }
    }

    // 调用 native 方法
    fun testJNI() {
        val result = add(10, 20)
        val greeting = hello("Android")
        val newArray = multiplyArray(intArrayOf(1, 2, 3), 2)
    }
}
```

#### Native 方法列表

| 方法名 | 参数 | 返回值 | 功能说明 |
|--------|------|--------|----------|
| `add` | Int, Int | Int | 两数相加 |
| `multiplyDouble` | Double, Double | Double | 浮点数相乘 |
| `calculateCircleArea` | Double | Double | 计算圆面积 |
| `isPrime` | Int | Boolean | 判断质数 |
| `hello` | String | String | 返回问候语 |
| `reverseString` | String | String | 反转字符串 |
| `toUpperCase` | String | String | 转大写 |
| `multiplyArray` | IntArray, Int | IntArray | 数组元素乘因子 |
| `sumArray` | IntArray | Int | 数组求和 |
| `sortArray` | IntArray | IntArray | 数组排序 |
| `isVowel` | Char | Boolean | 判断元音字母 |
| `maxOfTwo` | Int, Int | Int | 取最大值 |
| `factorial` | Int | Long | 计算阶乘 |

#### 注意事项
1. JNI 方法命名规范：`Java_包名_类名_方法名`（包名中的`.` 改为`_`）
2. 字符串处理需注意内存释放（`ReleaseStringUTFChars`）
3. 数组操作使用`GetArrayElements` 和`SetIntArrayRegion`
4. 布尔类型使用 `JNI_TRUE`和`JNI_FALSE`

---

## 依赖配置

### build.gradle.kts
```kotlin
// CameraX 核心依赖
val cameraxVersion = "1.3.1"
implementation("androidx.camera:camera-core:$cameraxVersion")
implementation("androidx.camera:camera-camera2:$cameraxVersion")
implementation("androidx.camera:camera-lifecycle:$cameraxVersion")
implementation("androidx.camera:camera-view:$cameraxVersion")
implementation("androidx.camera:camera-video:$cameraxVersion")
```

### AndroidManifest.xml 权限
```xml
<uses-permission android:name="android.permission.CAMERA" />
<uses-permission android:name="android.permission.RECORD_AUDIO" />
<uses-feature android:name="android.hardware.camera" android:required="false" />
```

---

## 使用说明

### 启动 Demo
应用启动后进入 `DemoActivity`，点击对应按钮进入各个功能模块。

### 拍照流程
1. 点击「拍照 Demo」按钮
2. 授予相机权限
3. 点击屏幕任意位置进行手动对焦
4. 点击底部拍照按钮拍摄
5. 照片保存到 `/Android/data/[包名]/files/camera_photos/`

### 录像流程
1. 点击「录像 Demo」按钮
2. 授予相机和录音权限
3. 点击录制按钮开始录制
4. 再次点击停止录制
5. 视频保存到 `/Android/data/[包名]/files/video_records/`

### 录音流程
1. 点击「录音 Demo」按钮
2. 授予录音权限
3. 点击录音按钮开始录制
4. 屏幕显示实时振幅
5. 再次点击停止录制
6. 音频保存到 `/Android/data/[包名]/files/audio_records/`

---

## 常见问题

### 1. 相机无法打开
- 检查是否授予了相机权限
- 确认没有其他应用占用相机

### 2. 录制视频没有声音
- 检查是否授予了录音权限
- 确认 `withAudioEnabled()` 已调用

### 3. 图片方向不正确
- 代码中已包含旋转校正逻辑
- 如仍有问题，检查 `sensorRotationDegrees` 获取

---

## 参考资料

- [CameraX 官方文档](https://developer.android.com/training/camerax)
- [MediaRecorder 文档](https://developer.android.com/reference/android/media/MediaRecorder)
- [GB28181 协议标准](http://www.gb688.cn/)
