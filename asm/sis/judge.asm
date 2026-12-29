; The judge: the only part of the loop that has to be trusted.

section .bss
alignb 16
body:   resb    BODY                    ; grown
alignb 16
child:  resb    BODY
alignb 8
gains:  resq    TRIALS
old:    resq    1

section .rodata
text BROKE, " broke: "

section .text

; Compares the child with its parent, never with a wish. It leaves its opinion
; in `mark`, `gain` and `cost`, and adds to `why` if an invariant broke.
challenge:
        push    rbx
        push    r12
        mov     qword [cost], 0
        mov     qword [gain], 0
        mov     byte [mark], '!'
        lea     rbx, [INVARIANTS]       ; what may never break
.never: cmp     qword [rbx], 0
        je      .trials
        inc     qword [cost]
        lea     rdi, [child]
        call    [rbx]
        test    eax, eax
        jz      .broke
        add     rbx, 24
        jmp     .never
.broke: mov     rdi, [why_end]
        add_text BROKE
        mov     rsi, [rbx + 8]
        mov     rcx, [rbx + 16]
        rep     movsb
        mov     [why_end], rdi
        jmp     .done

.trials:
        xor     r12d, r12d              ; what may get better: less is better
.round: inc     qword [cost]
        mov     qword [gains + r12 * 8], 0
        lea     rbx, [MEASURES]
.next:  cmp     qword [rbx], 0
        je      .end
        lea     rdi, [body]
        mov     esi, r12d
        call    [rbx]
        movsd   [old], xmm0
        lea     rdi, [child]
        mov     esi, r12d
        call    [rbx]
        movsd   xmm1, [old]
        movapd  xmm2, xmm1
        subsd   xmm2, xmm0
        xorpd   xmm3, xmm3
        ucomisd xmm1, xmm3
        je      .weigh
        andpd   xmm1, [UNSIGNED]
        divsd   xmm2, xmm1
.weigh: mulsd   xmm2, [rbx + 8]
        addsd   xmm2, [gains + r12 * 8]
        movsd   [gains + r12 * 8], xmm2
        add     rbx, 16
        jmp     .next
.end:   inc     r12d
        cmp     r12d, TRIALS
        jb      .round

        xorpd   xmm0, xmm0              ; the mean
        xor     ecx, ecx
.mean:  addsd   xmm0, [gains + rcx * 8]
        inc     ecx
        cmp     ecx, TRIALS
        jb      .mean
        cvtsi2sd xmm4, ecx
        divsd   xmm0, xmm4
        movsd   [gain], xmm0
        xorpd   xmm1, xmm1              ; and how sure we are of it
%if TRIALS > 1
.spread:
        dec     ecx
        movsd   xmm2, [gains + rcx * 8]
        subsd   xmm2, xmm0
        mulsd   xmm2, xmm2
        addsd   xmm1, xmm2
        test    ecx, ecx
        jnz     .spread
        mov     ecx, TRIALS - 1
        cvtsi2sd xmm3, ecx
        divsd   xmm1, xmm3
        divsd   xmm1, xmm4
        sqrtsd  xmm1, xmm1
%endif
        mulsd   xmm1, [DOUBT]
        subsd   xmm0, xmm1
        mov     byte [mark], '-'        ; when in doubt, keep
        ucomisd xmm0, [LEAST]
        jbe     .done
        mov     byte [mark], '+'
.done:  pop     r12
        pop     rbx
        ret
