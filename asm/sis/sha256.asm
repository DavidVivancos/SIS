; SHA-256, so that the ledger depends on nobody.

section .rodata
align 16
BEGIN:  dd      0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a
        dd      0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19
K:      dd      0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5
        dd      0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5
        dd      0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3
        dd      0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174
        dd      0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc
        dd      0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da
        dd      0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7
        dd      0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967
        dd      0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13
        dd      0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85
        dd      0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3
        dd      0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070
        dd      0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5
        dd      0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3
        dd      0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208
        dd      0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2

section .bss
alignb 16
hash:   resd    8                       ; the digest so far
words:  resd    64                      ; a block, and what grows from it
tail:   resb    128                     ; the last bytes, and their length

section .text

%macro mix 5                            ; %1 = %2 turned %3 ^ %4 ^ %5 places
        mov     %1, %2
        ror     %1, %5 - %4
        xor     %1, %2
        ror     %1, %4 - %3
        xor     %1, %2
        ror     %1, %3
%endmacro

; One block of 64 bytes at rsi. It leaves rsi at the next one.
sha_block:
        xor     ecx, ecx
.load:  lodsd
        bswap   eax
        mov     [words + rcx * 4], eax
        inc     ecx
        cmp     ecx, 16
        jb      .load
        push    rsi

.grow:  mov     edi, [words + rcx * 4 - 15 * 4]
        mov     eax, edi
        mov     edx, edi
        ror     eax, 7
        ror     edx, 18
        shr     edi, 3
        xor     eax, edx
        xor     eax, edi
        mov     edi, [words + rcx * 4 - 2 * 4]
        mov     esi, edi
        mov     edx, edi
        ror     esi, 17
        ror     edx, 19
        shr     edi, 10
        xor     esi, edx
        xor     esi, edi
        add     eax, esi
        add     eax, [words + rcx * 4 - 7 * 4]
        add     eax, [words + rcx * 4 - 16 * 4]
        mov     [words + rcx * 4], eax
        inc     ecx
        cmp     ecx, 64
        jb      .grow

        mov     r8d, [hash]             ; a
        mov     r9d, [hash + 4]         ; b
        mov     r10d, [hash + 8]        ; c
        mov     r11d, [hash + 12]       ; d
        mov     r12d, [hash + 16]       ; e
        mov     r13d, [hash + 20]       ; f
        mov     r14d, [hash + 24]       ; g
        mov     r15d, [hash + 28]       ; h
        xor     ecx, ecx
.round: mix     eax, r12d, 6, 11, 25
        add     eax, r15d
        add     eax, [K + rcx * 4]
        add     eax, [words + rcx * 4]
        mov     edx, r13d               ; e chooses between f and g
        xor     edx, r14d
        and     edx, r12d
        xor     edx, r14d
        add     eax, edx
        mix     edi, r8d, 2, 13, 22
        mov     edx, r8d                ; what most of a, b and c say
        mov     esi, r8d
        or      edx, r9d
        and     esi, r9d
        and     edx, r10d
        or      edx, esi
        add     edi, edx
        mov     r15d, r14d
        mov     r14d, r13d
        mov     r13d, r12d
        lea     r12d, [r11 + rax]
        mov     r11d, r10d
        mov     r10d, r9d
        mov     r9d, r8d
        lea     r8d, [rax + rdi]
        inc     ecx
        cmp     ecx, 64
        jb      .round

        add     [hash], r8d
        add     [hash + 4], r9d
        add     [hash + 8], r10d
        add     [hash + 12], r11d
        add     [hash + 16], r12d
        add     [hash + 20], r13d
        add     [hash + 24], r14d
        add     [hash + 28], r15d
        pop     rsi
        ret

; The digest of some bytes, as lower-case hexadecimal. rsi = the bytes,
; rdx = how many, ecx = how many digits we want, rdi = where they go.
digest:
        push    rbx
        push    r12
        push    r13
        push    r14
        push    r15
        push    rdi
        push    rcx
        push    rdx
        movdqa  xmm0, [BEGIN]
        movdqa  xmm1, [BEGIN + 16]
        movdqa  [hash], xmm0
        movdqa  [hash + 16], xmm1
        mov     rbx, rdx
.whole: cmp     rbx, 64
        jb      .last
        call    sha_block
        sub     rbx, 64
        jmp     .whole

.last:  lea     rdi, [tail]             ; what is left, a one, zeros and the length
        mov     ecx, ebx
        rep     movsb
        mov     byte [rdi], 0x80
        inc     rdi
        lea     rcx, [tail + 128]
        sub     rcx, rdi
        xor     eax, eax
        rep     stosb
        pop     rax
        shl     rax, 3
        bswap   rax
        lea     rsi, [tail]
        cmp     ebx, 56
        jae     .two
        mov     [tail + 56], rax
        jmp     .one
.two:   mov     [tail + 120], rax
        call    sha_block
.one:   call    sha_block

        pop     rcx
        pop     rdi
        lea     rsi, [hash]
.word:  lodsd
        mov     r8d, 8
.digit: rol     eax, 4
        mov     edx, eax
        and     edx, 15
        mov     dl, [HEX + rdx]
        mov     [rdi], dl
        inc     rdi
        dec     ecx
        jz      .done
        dec     r8d
        jnz     .digit
        jmp     .word
.done:  pop     r15
        pop     r14
        pop     r13
        pop     r12
        pop     rbx
        ret
