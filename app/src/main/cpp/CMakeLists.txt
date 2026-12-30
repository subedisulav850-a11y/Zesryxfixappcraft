cmake_minimum_required(VERSION 3.22.1)
project(zesty_core)
add_library(zesty_core SHARED
    native-lib.cpp
    protect.cpp
)
find_library(log-lib log)
find_library(android-lib android)
find_library(z-lib z)
target_link_libraries(zesty_core ${log-lib} ${android-lib} ${z-lib})
target_compile_options(zesty_core PRIVATE -fvisibility=hidden -O3 -ffunction-sections -fdata-sections)
