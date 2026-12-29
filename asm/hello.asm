; hello.asm - a program that learns to say hello
;
;     nasm -f bin -o hello hello.asm && chmod +x hello
;     ./hello 200
;
; There is no source to edit here and no compiler to call again: the file that
; runs is the file that changes. It has 512 bytes, one sector of an old disk.
; x86-64, Linux, no libraries.

bits 64
org 0x400000

%macro set 2                            ; a small number: 3 bytes instead of 5
        push    %2
        pop     %1
%endmacro

; What Linux reads before it runs a program. It does not look at all of it, so
; the wish and two small routines live in the holes.

file:   db      0x7F, "ELF", 2, 1, 1, 0 ; a program of 64 bits
write:  set     rax, 1                  ;   (hole of 8 bytes)
        syscall
        ret
        times   16 - ($ - file) db 0
        dw      2, 62                   ; for this family of processors
        dd      1
        dq      start                   ; it begins there
        dq      part - file             ; and the rest is described there
want:   db      "hello, world"          ;   (hole of 12) intent: what we want
        dw      64, 56
part:   dd      1, 7                    ; one part, to read, write and run:
        dq      0, file                 ; the whole file
open:   set     rax, 2                  ;   (hole of 8 bytes)
        syscall
        xchg    eax, edi
        ret
        times   32 - ($ - part) db 0
        dq      size, size + 16384      ; with some empty memory after it
        dq      4096

tries:  db      " tries: "
body:   db      "zqjx mwvkp f", 10      ; body: the loop grows this
abc:    db      " ,abcdefghijklmnopqrstuvwxyz"
self:   db      "/proc/self/exe", 0
ledger: db      "hello.ledger", 0

misses: mov     esi, body               ; judge: fewer is better
        mov     edi, want
        set     rcx, 12
        xor     eax, eax
.next:  cmpsb
        je      .same
        inc     eax
.same:  loop    .next
        ret

start:  pop     rcx                     ; the words of the command
        pop     rsi
        pop     rsi
        dec     ecx
        jz      .say                    ; without a budget it only speaks
        xor     ebx, ebx                ; budget: how many tries
        mov     edi, line               ; the ledger will begin with it
.digit: lodsb
        stosb
        sub     al, '0'
        cmp     al, 9
        ja      .ready
        movzx   eax, al
        imul    ebx, ebx, 10
        add     ebx, eax
        jmp     .digit
.ready: dec     edi
        mov     esi, tries              ; and with the old body
        set     rcx, 20
        rep     movsb
        mov     eax, " -> "
        stosd
        push    rdi

.try:   dec     ebx
        js      .change
        call    misses
        push    rax                     ; how bad it is now
        push    rax
        push    rsp                     ; maker: blind, one letter
        pop     rdi
        set     rsi, 8
        xor     edx, edx
        mov     eax, 318                ; getrandom
        syscall
        pop     rax                     ; 64 bits of real dice
        set     rcx, 12
        div     rcx
        push    rdx                     ; the place
        xor     edx, edx
        mov     cl, 28
        div     rcx
        mov     al, [abc + rdx]         ; the letter
        pop     rsi
        xchg    al, [body + rsi]
        push    rax
        push    rsi
        call    misses
        pop     rsi
        pop     rdx
        pop     rcx
        cmp     eax, ecx                ; decide
        jb      .try
        mov     [body + rsi], dl        ; not better: the old letter comes back
        jmp     .try

.change:                                ; boundary: twelve bytes of this file
        mov     esi, me
        call    whoami
        mov     esi, new
        call    whoami
        mov     byte [rsi + rax], '~'
        push    rsi
        pop     rdi
        mov     esi, 0x241              ; a new file, to write in it
        mov     edx, 0755o              ; and to run it
        call    open
        mov     esi, file               ; the program in memory is the file
        mov     edx, size
        call    write
        cmp     eax, size               ; only a whole body takes the place
        jne     .end                    ; of the old one
        mov     edi, new
        mov     esi, me
        set     rax, 82                 ; rename
        syscall

        pop     rdi                     ; ledger: what happened
        mov     esi, body
        set     rcx, 13
        rep     movsb
        push    rdi
        mov     edi, ledger
        mov     esi, 0x441              ; a file to write at its end
        mov     edx, 0644o
        call    open
        pop     rdx
        mov     esi, line
        sub     edx, esi
        call    write

.say:   set     rdi, 1
        mov     esi, body
        set     rdx, 13
        call    write
        xor     ebx, ebx
.end:   xchg    edi, ebx                ; not 0 if it could not write itself
        set     rax, 60                 ; exit
        syscall

whoami: mov     edi, self               ; writes at rsi the place of this file
        mov     edx, 4095
        set     rax, 89                 ; readlink
        syscall
        ret

        times   512 - ($ - file) db 0
size    equ     $ - file

absolute $                              ; the empty memory
line:   resb    64
me:     resb    4096
new:    resb    4097
