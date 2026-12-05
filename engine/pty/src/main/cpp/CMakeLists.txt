cmake_minimum_required(VERSION 3.31)
project(vertex-pty C)

add_library(vertex-pty SHARED vertex_pty.c)

target_link_libraries(vertex-pty PRIVATE log)

target_compile_options(vertex-pty PRIVATE
    -Wall -Wextra -Werror
    -fstack-protector-strong
    -D_FORTIFY_SOURCE=2
    -ffunction-sections -fdata-sections
)

target_link_options(vertex-pty PRIVATE
    -Wl,--gc-sections
    -Wl,-z,relro
    -Wl,-z,now
    -Wl,-z,max-page-size=16384
    -Wl,--build-id=sha1
)


set_target_properties(vertex-pty PROPERTIES
    C_STANDARD 11
    C_STANDARD_REQUIRED YES
)
