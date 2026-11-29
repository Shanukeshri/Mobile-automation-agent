cmake_minimum_required(VERSION 3.22.1)
project(llama_bridge LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

add_library(llama-bridge SHARED
    src/main/cpp/llama_bridge.cpp
)

find_library(log-lib log)
find_library(android-lib android)

target_include_directories(llama-bridge PRIVATE
    src/main/cpp
)

target_link_libraries(llama-bridge
    ${log-lib}
    ${android-lib}
)
