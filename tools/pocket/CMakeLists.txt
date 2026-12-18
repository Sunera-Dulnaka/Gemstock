cmake_minimum_required(VERSION 3.16)
project(gemstock_pocket VERSION 1.0.0 LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)
if(NOT CMAKE_BUILD_TYPE AND NOT CMAKE_CONFIGURATION_TYPES)
  set(CMAKE_BUILD_TYPE Release)
endif()

if(MSVC)
  add_compile_options(/W4 /permissive- /utf-8)
else()
  add_compile_options(-Wall -Wextra -Wpedantic -Wshadow -Wconversion)
endif()

add_library(pocket_core
  src/csv.cpp
  src/stone.cpp
  src/code_index.cpp
  src/format.cpp)
target_include_directories(pocket_core PUBLIC include)

add_executable(gemstock-pocket src/main.cpp)
target_link_libraries(gemstock-pocket PRIVATE pocket_core)

include(CTest)
if(BUILD_TESTING)
  add_executable(pocket_tests tests/test_main.cpp)
  target_link_libraries(pocket_tests PRIVATE pocket_core)
  add_test(NAME pocket_tests COMMAND pocket_tests)
  add_test(NAME cli_finds_a_stone
           COMMAND gemstock-pocket ${CMAKE_CURRENT_SOURCE_DIR}/tests/sample-export.csv --find "bs 0001" --no-color)
  set_tests_properties(cli_finds_a_stone PROPERTIES PASS_REGULAR_EXPRESSION "BS-0001.*Blue Sapphire")
  add_test(NAME cli_reports_unknown_code
           COMMAND gemstock-pocket ${CMAKE_CURRENT_SOURCE_DIR}/tests/sample-export.csv --find ZZ-9 --no-color)
  set_tests_properties(cli_reports_unknown_code PROPERTIES WILL_FAIL TRUE)
endif()

install(TARGETS gemstock-pocket RUNTIME DESTINATION bin)
