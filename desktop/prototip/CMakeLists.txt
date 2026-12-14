cmake_minimum_required(VERSION 3.21)
project(DrawGuidanceMasaustuPrototip VERSION 0.1.0 LANGUAGES CXX)

# Masaüstü (Windows) arayüz prototipi: mobil yatay tasarımın Qt 6.12 Widgets uyarlaması.
# Arka planda hiçbir işlem çalışmaz (kayıt, ağ, çizim motoru yok); yalnız ekranlar ve akış.
set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
find_package(Qt6 6.8 REQUIRED COMPONENTS Widgets Svg)
qt_standard_project_setup()
set(CMAKE_AUTORCC ON)

file(GLOB SRC CONFIGURE_DEPENDS src/*.cpp src/*.h)
set(RES resources.qrc)
if(WIN32)
  list(APPEND RES app.rc)
endif()
qt_add_executable(DrawGuidance WIN32 ${SRC} ${RES})
target_link_libraries(DrawGuidance PRIVATE Qt6::Widgets Qt6::Svg)
