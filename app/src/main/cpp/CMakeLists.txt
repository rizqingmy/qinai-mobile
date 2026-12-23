cmake_minimum_required(VERSION 3.22.1)
project("qing_llama" VERSION 1.0.0 LANGUAGES C CXX)

set(CMAKE_C_STANDARD 11)
set(CMAKE_C_STANDARD_REQUIRED ON)
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

if(ANDROID_ABI STREQUAL "arm64-v8a")
    set(GGML_SYSTEM_ARCH "ARM")
endif()

set(LLAMA_SRC "${CMAKE_CURRENT_LIST_DIR}/llama.cpp")
add_subdirectory("${LLAMA_SRC}" build-llama)

add_library(qing_llama SHARED
    qing_llama_jni.cpp
)

target_include_directories(qing_llama PRIVATE
    "${LLAMA_SRC}"
    "${LLAMA_SRC}/common"
    "${LLAMA_SRC}/include"
    "${LLAMA_SRC}/ggml/include"
)

target_link_libraries(qing_llama
    llama
    llama-common
    android
    log
)
