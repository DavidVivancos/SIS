; Can it find an answer that nobody has given it? Section 2.7.
;
;     build/sine
;
; A sine for a machine that has none: three coefficients, four multiplications.

%define BODY    24                      ; three numbers of 8 bytes
%define TRIALS  1
%define POINTS  257                     ; from 0 to 90 degrees
%include "sis/sis.asm"
%include "sis/book.asm"

text PURPOSE, "sine from 0 to 90 degrees in four multiplications"
text WILD, "no wild numbers"
text NUDGE, "nudge"

section .rodata
align 16
TAYLOR: dq      1.0                     ; what the textbook says
        dq      -0.16666666666666666
        dq      0.008333333333333333
PI:     dq      3.141592653589793
PARTS:  dq      512.0
TWO:    dq      2.0
HALF:   dq      0.5
WIDTH:  dq      5.0                     ; steps from a millionth to a tenth,
LOW:    dq      -6.0                    ; in powers of ten
INVARIANTS:
        dq      no_wild_numbers, WILD, WILD.size
        dq      0
MEASURES:
        dq      worst_error, 1.0
        dq      0
DOUBT:  dq      0.0
LEAST:  dq      0.0

section .bss
alignb 16
truth:  resq    2 * POINTS              ; an angle and its sine
step:   resq    1
move:   resq    3

section .text

; This is what the loop improves. xmm0 = an angle, rdi = three coefficients;
; xmm0 = its sine.
sine:   movapd  xmm1, xmm0
        mulsd   xmm1, xmm0
        movsd   xmm2, [rdi + 16]
        mulsd   xmm2, xmm1
        addsd   xmm2, [rdi + 8]
        mulsd   xmm2, xmm1
        addsd   xmm2, [rdi]
        mulsd   xmm0, xmm2
        ret

worst_error:                            ; rdi = a body; xmm0 = its largest error
        lea     rsi, [truth]
        mov     ecx, POINTS
        xorpd   xmm3, xmm3
.next:  movsd   xmm0, [rsi]
        call    sine
        subsd   xmm0, [rsi + 8]
        andpd   xmm0, [UNSIGNED]
        maxsd   xmm3, xmm0
        add     rsi, 16
        dec     ecx
        jnz     .next
        movapd  xmm0, xmm3
        ret

no_wild_numbers:                        ; rdi = a body; eax = is it true?
        mov     ecx, 3
        xor     eax, eax
.next:  movsd   xmm0, [rdi + rcx * 8 - 8]
        andpd   xmm0, [UNSIGNED]
        ucomisd xmm0, [TWO]
        jae     .no
        dec     ecx
        jnz     .next
        inc     eax
.no:    ret

inside: mov     eax, 1
        ret

; Moves one coefficient, or all of them together, by a blind amount.
suppose:
        push    rbx
        push    r12
        push    rdi
        call    rng_unit
        mulsd   xmm0, [WIDTH]
        addsd   xmm0, [LOW]
        call    power_of_ten
        movsd   [step], xmm0
        mov     ecx, 3
        call    rng_below
        mov     ebx, eax
        call    rng_unit
        ucomisd xmm0, [HALF]
        jae     .one
        mov     ebx, 3                  ; all
.one:   pop     rdi
        add_text NUDGE
        xor     r12d, r12d
.next:  xorpd   xmm0, xmm0
        cmp     ebx, 3
        je      .move
        cmp     ebx, r12d
        jne     .stay
.move:  call    rng_normal
        mulsd   xmm0, [step]
.stay:  movsd   [move + r12 * 8], xmm0
        add_char ' '
        mov     ecx, 9
        call    put_signed
        inc     r12d
        cmp     r12d, 3
        jb      .next
        pop     r12
        pop     rbx
        ret

build:  mov     ecx, 3
.next:  movsd   xmm0, [child + rcx * 8 - 8]
        addsd   xmm0, [move + rcx * 8 - 8]
        movsd   [child + rcx * 8 - 8], xmm0
        dec     ecx
        jnz     .next
        ret

power_of_ten:                           ; xmm0 = ten to the power of xmm0
        movsd   [step], xmm0
        fldl2t                          ; that is a power of two,
        fmul    qword [step]
        fld     st0                     ; with a whole part and the rest
        frndint
        fsub    st1, st0
        fxch
        f2xm1
        fld1
        faddp
        fscale
        fstp    st1
        fstp    qword [step]
        movsd   xmm0, [step]
        ret

show:                                   ; rsi = a body; its error and its numbers
        push    rbx
        mov     rbx, rsi
        push    rdi
        mov     rdi, rsi
        call    worst_error
        pop     rdi
        mov     ecx, 6
        call    put_real
        add_text OPEN
        movsd   xmm0, [rbx]
        mov     ecx, 7
        call    put_real
        add_text COMMA
        movsd   xmm0, [rbx + 8]
        mov     ecx, 7
        call    put_real
        add_text COMMA
        movsd   xmm0, [rbx + 16]
        mov     ecx, 7
        call    put_real
        add_text CLOSE
        pop     rbx
        ret

text TEXTBOOK, "textbook   "
text THE_LOOP, "the loop   "
text OPEN, "   ("
text COMMA, ", "
text CLOSE, ")", 10
text WON, " improvements in "
text TRIED, " attempts, "
text BETTER, " times better", 10

global _start
_start: xor     ecx, ecx                ; the truth: this processor knows it
        lea     rdi, [truth]
.angle: cvtsi2sd xmm0, ecx
        mulsd   xmm0, [PI]
        divsd   xmm0, [PARTS]
        movsd   [rdi], xmm0
        fld     qword [rdi]
        fsin
        fstp    qword [rdi + 8]
        add     rdi, 16
        inc     ecx
        cmp     ecx, POINTS
        jb      .angle

        lea     rsi, [TAYLOR]
        lea     rdi, [body]
        mov     ecx, BODY
        rep     movsb
        mov     qword [units], 20000 * 3
        call    ledger_new
        call    begin
        call    run

        lea     rdi, [page]
        add_text TEXTBOOK
        lea     rsi, [TAYLOR]
        call    show
        add_text THE_LOOP
        lea     rsi, [body]
        call    show
        push    rdi
        mov     al, '+'
        call    ledger_sum
        pop     rdi
        call    put_number
        add_text WON
        mov     rax, [ledger_lines]
        dec     rax
        call    put_number
        add_text TRIED
        push    rdi
        lea     rdi, [body]
        call    worst_error
        movsd   [step], xmm0
        lea     rdi, [TAYLOR]
        call    worst_error
        divsd   xmm0, [step]
        cvtsd2si rax, xmm0
        pop     rdi
        call    put_number
        add_text BETTER
        reason  "2.7"
