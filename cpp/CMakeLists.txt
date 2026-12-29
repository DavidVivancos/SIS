# Self Improving Software, in C++20 and with no dependencies.
#
#     cmake -B build && cmake --build build --config Release
#     ctest --test-dir build -C Release
#
# The library is only headers. Without cmake, any example is one line:
#
#     g++ -std=c++20 -O2 -ffp-contract=off -I. -o sine examples/sine.cpp
cmake_minimum_required(VERSION 3.20)
project(sis VERSION 1.0.0 LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)
if(NOT CMAKE_BUILD_TYPE AND NOT CMAKE_CONFIGURATION_TYPES)
  set(CMAKE_BUILD_TYPE Release)
endif()

add_library(sis INTERFACE)
target_include_directories(sis INTERFACE ${CMAKE_CURRENT_SOURCE_DIR})
if(MSVC)
  target_compile_options(sis INTERFACE /W3 /utf-8)
else()
  # one rounding for each operation, or the last digits depend on the processor
  target_compile_options(sis INTERFACE -Wall -Wextra -ffp-contract=off)
endif()

file(GLOB examples CONFIGURE_DEPENDS examples/*.cpp)
if(NOT UNIX)
  list(FILTER examples EXCLUDE REGEX outside_maker)     # it calls other programs
endif()
foreach(source ${examples})
  get_filename_component(name ${source} NAME_WE)
  add_executable(${name} ${source})
  target_link_libraries(${name} sis)
endforeach()

enable_testing()
foreach(name core stub)
  add_executable(test_${name} tests/${name}.cpp)
  target_link_libraries(test_${name} sis)
  target_include_directories(test_${name} PRIVATE examples)
  add_test(NAME ${name} COMMAND test_${name}
           WORKING_DIRECTORY ${CMAKE_CURRENT_SOURCE_DIR})
endforeach()
