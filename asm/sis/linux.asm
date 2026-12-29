; What we ask of Linux, and nothing else.

%define SYS_read   0
%define SYS_write  1
%define SYS_open   2
%define SYS_close  3
%define SYS_mmap   9
%define SYS_exit   60
%define SYS_mkdir  83

%define TO_READ    0                    ; ways to open a file
%define TO_WRITE   0x241                ;   new and empty
%define TO_ADD     0x442                ;   to read it, and to write at its end

%macro linux 1                          ; linux write
        mov     eax, SYS_%1
        syscall
%endmacro

section .bss
page:   resb    1024                    ; what we are going to say

section .text

say:                                    ; the page, from its beginning to rdi
        lea     rsi, [page]
        mov     rdx, rdi
        sub     rdx, rsi
        mov     edi, 1
        linux   write
        ret

fail:                                   ; the page is a complaint: say it and stop
        mov     byte [rdi], 10
        lea     rsi, [page]
        lea     rdx, [rdi + 1]
        sub     rdx, rsi
        mov     edi, 2
        linux   write
        mov     edi, 1
        linux   exit

room:                                   ; rsi = bytes; rax = empty memory for them
        xor     edi, edi
        mov     edx, 3                  ; to read and write
        mov     r10d, 0x4022            ; ours alone, and only real when used
        mov     r8, -1
        xor     r9d, r9d
        linux   mmap
        test    rax, rax
        js      .none
        ret
.none:  lea     rdi, [page]
        add_text NO_ROOM
        jmp     fail
text NO_ROOM, "there is not enough memory"

read_file:                              ; rdi = file, rsi = where, rdx = at most;
        push    rbx                     ; rax = the room that is left, or -1
        push    rbp
        push    r12
        mov     ebx, edi
        mov     rbp, rsi
        lea     r12, [rsi + rdx]
.more:  mov     edi, ebx
        mov     rsi, rbp
        mov     rdx, r12
        sub     rdx, rbp
        jz      .done
        linux   read
        test    rax, rax
        jz      .done
        js      .error
        add     rbp, rax
        jmp     .more
.error: lea     rbp, [r12 + 1]
.done:  mov     rax, r12
        sub     rax, rbp
        pop     r12
        pop     rbp
        pop     rbx
        ret
