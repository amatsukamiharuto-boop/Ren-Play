cmake_minimum_required(VERSION 3.22.1)
project(renplay_native CXX)

add_library(renplay_native SHARED renplay_jni.cpp)
find_library(log-lib log)
find_library(android-lib android)
target_link_libraries(renplay_native ${log-lib} ${android-lib} dl)
