cmake_minimum_required(VERSION 3.22.1)
project(mixdj_dsp LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

add_library(mixdj_dsp SHARED jni_bridge.cpp)
target_include_directories(mixdj_dsp PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/../../../../engine/include)
target_compile_options(mixdj_dsp PRIVATE -O3 -ffast-math -Wall -Wextra)
target_link_options(mixdj_dsp PRIVATE "-Wl,-z,max-page-size=16384")
