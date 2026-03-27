# CMake 最低版本要求
cmake_minimum_required(VERSION 3.22.1)

# 项目定义
project("walletdemo-jni")

# 设置 C++ 标准
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# 添加 JNI 头文件路径
include_directories(${CMAKE_SOURCE_DIR})

# 添加 native 库
add_library(
        native-lib
        SHARED
        native-lib.cpp)

# 查找系统库
find_library(
        log-lib
        android)

# 链接库
target_link_libraries(
        native-lib
        ${log-lib})
