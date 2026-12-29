; How numbers are written down. A ledger is made of bytes, so every language
; has to write them in the same way. In all these routines rdi is the place of
; the next character, before and after.

%macro text 2+                          ; text NAME, "words": and NAME.size
        [section .rodata]
%1:     db      %2
%1.size equ     $ - %1
        __SECT__
%endmacro

%macro add_text 1                       ; add_text NAME
        lea     rsi, [%1]
        mov     ecx, %1.size
        rep     movsb
%endmacro

%macro add_char 1                       ; add_char ':'
        mov     byte [rdi], %1
        inc     rdi
%endmacro

section .rodata
align 16
UNSIGNED: dq    0x7FFFFFFFFFFFFFFF, 0x7FFFFFFFFFFFFFFF
BIGGEST:  dq    9.0e9                   ; more digits than this do not fit
HEX:      db    "0123456789abcdef"

section .text

put_number:                             ; rax = a whole number
        xor     ecx, ecx
put_columns:                            ; ecx = columns to fill with spaces
        mov     r8b, ' '
put_filled:                             ; r8b = the filler
        lea     rsi, [rsp - 8]
        mov     r9, rsi
        mov     r10d, 10
.digit: xor     edx, edx                ; from the last digit to the first
        div     r10
        add     dl, '0'
        dec     rsi
        mov     [rsi], dl
        dec     ecx
        test    rax, rax
        jnz     .digit
.fill:  dec     ecx
        js      .copy
        dec     rsi
        mov     [rsi], r8b
        jmp     .fill
.copy:  mov     rcx, r9
        sub     rcx, rsi
        rep     movsb
        ret

put_signed:                             ; +0.250000: xmm0 = a number,
        movmskpd eax, xmm0              ; ecx = how many decimals, from 1 to 9
        test    al, 1
        jnz     put_real.minus
        add_char '+'
        jmp     put_real.size
put_real:                               ; 0.250000 or -0.250000
        movmskpd eax, xmm0
        test    al, 1
        jz      .size
.minus: add_char '-'
.size:  andpd   xmm0, [UNSIGNED]
        minsd   xmm0, [BIGGEST]
        mov     r11d, ecx
        mov     eax, 1
.scale: imul    rax, rax, 10
        dec     ecx
        jnz     .scale
        cvtsi2sd xmm1, rax
        mulsd   xmm0, xmm1
        mov     rcx, rax
        cvtsd2si rax, xmm0              ; the nearest whole number
        xor     edx, edx
        div     rcx
        push    rdx
        call    put_number              ; before the point
        add_char '.'
        pop     rax
        mov     ecx, r11d
        mov     r8b, '0'
        jmp     put_filled              ; and after it

read_number:                            ; rsi = digits; rax = the number they say
        xor     eax, eax
.digit: movzx   edx, byte [rsi]
        sub     edx, '0'
        cmp     edx, 9
        ja      .done
        lea     rax, [rax + rax * 4]
        lea     rax, [rdx + rax * 2]
        inc     rsi
        jmp     .digit
.done:  ret
