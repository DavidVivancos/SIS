; Can a life continue in another language? Section 2.6.
;
;     build/hello_loop state 400
;
; The state is two plain files, `body` and `ledger`. Stop it, start it again,
; or let another language go on from there, and compare.

%define BODY    12
%define TRIALS  1
%include "sis/sis.asm"
%include "sis/book.asm"

text PURPOSE, "say hello"
text TWELVE, "twelve letters"
text ALPHABET, "only the alphabet"
text SEED, "zqjx mwvkp f"

section .rodata
WANT:   db      "hello, world"
ABC:    db      " ,abcdefghijklmnopqrstuvwxyz"
ABC.size equ    $ - ABC
align 8
INVARIANTS:
        dq      twelve_letters, TWELVE, TWELVE.size
        dq      only_the_alphabet, ALPHABET, ALPHABET.size
        dq      0
MEASURES:
        dq      misses, 1.0
        dq      0
DOUBT:  dq      0.0
LEAST:  dq      0.0

section .bss
spot:   resq    1
letter: resb    1

section .text

inside: mov     eax, 1                  ; a body of twelve bytes cannot grow
        ret

twelve_letters:                         ; rdi = a body; eax = is it true?
        xor     eax, eax                ; no empty place in it
        mov     ecx, BODY
        repne   scasb
        setne   al
        ret

only_the_alphabet:
        mov     rsi, rdi
        mov     edx, BODY
.next:  lodsb
        lea     rdi, [ABC]
        mov     ecx, ABC.size
        repne   scasb
        jne     .no
        dec     edx
        jnz     .next
        mov     eax, 1
        ret
.no:    xor     eax, eax
        ret

misses:                                 ; rdi = a body; xmm0 = letters that are wrong
        lea     rsi, [WANT]
        mov     ecx, BODY
        xor     eax, eax
.next:  cmpsb
        je      .same
        inc     eax
.same:  dec     ecx
        jnz     .next
        cvtsi2sd xmm0, eax
        ret

suppose:                                ; blind: it knows the alphabet and
        mov     ecx, BODY               ; nothing else
        call    rng_below
        mov     [spot], rax
        call    put_number
        add_char ':'
        mov     ecx, ABC.size
        call    rng_below
        mov     al, [ABC + rax]
        mov     [letter], al
        cmp     al, ' '
        jne     .say
        mov     al, '_'
.say:   stosb
        ret

build:  mov     rax, [spot]
        mov     cl, [letter]
        mov     [child + rax], cl
        ret

section .rodata
STATE:  db      "state", 0
text FILE_BODY, "/body", 0
text FILE_LEDGER, "/ledger", 0
text TOO_LONG, "that place has too long a name"
text ATTEMPTS, " attempts, "
text MISSES, " misses: "

section .bss
place:  resb    4096
rest:   resb    64

global _start
section .text
_start: mov     rbx, [rsp + 16]         ; the first word: a folder
        mov     r12, 400                ; the second one: how many cycles
        cmp     qword [rsp], 2
        ja      .cycles
        je      .named
        lea     rbx, [STATE]
        jmp     .folder
.cycles:
        mov     rsi, [rsp + 24]
        call    read_number
        mov     r12, rax
.named: cmp     byte [rbx], 0
        jne     .folder
        lea     rbx, [STATE]
.folder:
        shl     r12, 2                  ; every cycle costs four units
        mov     [units], r12

        mov     rsi, rbx                ; make the folder, and those above it
        lea     rdi, [place]
        lea     r13, [place + 4000]
.copy:  cmp     rdi, r13
        jae     .long
        lodsb
        test    al, al
        jz      .make
        cmp     al, '/'
        jne     .char
.make:  mov     byte [rdi], 0
        push    rax
        push    rsi
        push    rdi
        lea     rdi, [place]
        mov     esi, 0755o
        linux   mkdir
        pop     rdi
        pop     rsi
        pop     rax
.char:  stosb
        test    al, al
        jnz     .copy
        lea     r13, [rdi - 1]          ; where the folder ends

        lea     rsi, [SEED]             ; the body: the one of the folder, or the seed
        lea     rdi, [body]
        mov     ecx, BODY
        rep     movsb
        mov     rdi, r13
        add_text FILE_BODY
        lea     rdi, [place]
        mov     esi, TO_READ
        linux   open
        test    eax, eax
        js      .ledger
        mov     edi, eax
        lea     rsi, [rest]
        mov     edx, 64
        call    read_file
        cmp     eax, 64 - BODY
        jne     .stranger
        lea     rsi, [rest]
        lea     rdi, [body]
        mov     ecx, BODY
        rep     movsb

.ledger:
        mov     rdi, r13
        add_text FILE_LEDGER
        lea     rdi, [place]
        mov     esi, TO_ADD
        call    ledger_open
        call    begin
        call    run

        mov     rdi, r13
        add_text FILE_BODY
        lea     rdi, [place]
        mov     esi, TO_WRITE
        mov     edx, 0644o
        linux   open
        mov     edi, eax
        lea     rsi, [body]
        mov     edx, BODY
        linux   write

        lea     rdi, [page]
        mov     rax, [ledger_lines]
        dec     rax
        call    put_number
        add_text ATTEMPTS
        push    rdi
        lea     rdi, [body]
        call    misses
        cvtsd2si rax, xmm0
        pop     rdi
        call    put_number
        add_text MISSES
        lea     rsi, [body]
        mov     ecx, BODY
        rep     movsb
        add_char 10
        reason  "2.6"

.stranger:
        lea     rdi, [page]
        add_text STRANGER
        jmp     fail
.long:  lea     rdi, [page]
        add_text TOO_LONG
        jmp     fail
