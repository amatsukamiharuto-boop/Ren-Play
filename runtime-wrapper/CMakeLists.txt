# Membangun librenpy_runtime{7,8}.so. Ini proyek NDK terpisah dari :app.
#
# Variabel yang harus diberikan (-D...):
#   PY_MAJOR        7 atau 8
#   PY_INCLUDE_DIR  folder header Python (Python.h) untuk ABI yang dibangun
#   PY_LIB          path libpython (.so) hasil cross-compile untuk ABI yang dibangun
cmake_minimum_required(VERSION 3.22.1)
project(renpy_runtime CXX)

if(NOT PY_MAJOR OR NOT PY_INCLUDE_DIR OR NOT PY_LIB)
  message(FATAL_ERROR "Set -DPY_MAJOR=7|8 -DPY_INCLUDE_DIR=... -DPY_LIB=...")
endif()

add_library(renpy_runtime${PY_MAJOR} SHARED renplay_runtime.cpp)
target_compile_definitions(renpy_runtime${PY_MAJOR} PRIVATE PY_MAJOR=${PY_MAJOR})
target_include_directories(renpy_runtime${PY_MAJOR} PRIVATE ${PY_INCLUDE_DIR})
find_library(log-lib log)
find_library(android-lib android)
target_link_libraries(renpy_runtime${PY_MAJOR} ${PY_LIB} ${log-lib} ${android-lib})
