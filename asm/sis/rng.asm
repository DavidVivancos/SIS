; SplitMix64: the same numbers in every language, for ever.

section .rodata
align 8
SHRINK: dq      0x3CA0000000000000      ; one divided by two to the power of 53
SIX:    dq      6.0

section .bss
alignb 8
dice:   resq    1                       ; the whole state

section .text

rng_next:                               ; rax = 64 blind bits
        mov     rax, 0x9E3779B97F4A7C15
        add     rax, [dice]
        mov     [dice], rax
        mov     rdx, rax
        shr     rdx, 30
        xor     rax, rdx
        mov     rdx, 0xBF58476D1CE4E5B9
        imul    rax, rdx
        mov     rdx, rax
        shr     rdx, 27
        xor     rax, rdx
        mov     rdx, 0x94D049BB133111EB
        imul    rax, rdx
        mov     rdx, rax
        shr     rdx, 31
        xor     rax, rdx
        ret

rng_below:                              ; rax = a whole number from 0 to ecx - 1
        call    rng_next
        xor     edx, edx
        mov     ecx, ecx
        div     rcx
        mov     rax, rdx
        ret

rng_unit:                               ; xmm0 = a number in [0, 1)
        call    rng_next
        shr     rax, 11
        cvtsi2sd xmm0, rax
        mulsd   xmm0, [SHRINK]
        ret

rng_normal:                             ; xmm0 = the sum of twelve uniforms, less
        xorpd   xmm1, xmm1              ; six: plain, portable, good enough
        mov     ecx, 12
.next:  call    rng_unit
        addsd   xmm1, xmm0
        dec     ecx
        jnz     .next
        movapd  xmm0, xmm1
        subsd   xmm0, [SIX]
        ret
