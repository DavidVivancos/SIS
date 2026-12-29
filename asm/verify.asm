; Checks a ledger written by anybody, in any language, and sums it up.
;
;     build/verify state/ledger

bits 64
default rel
%include "sis/text.asm"
%include "sis/linux.asm"
%include "sis/rng.asm"
%include "sis/sha256.asm"
%include "sis/ledger.asm"

text WHICH, "which ledger?"
text ENTRIES, " entries, chain intact, "
text SPENT, " units spent", 10
text SPACES, "   "

section .rodata
MARKS:  db      "+-!<z=", 0

global _start
section .text
_start: lea     rdi, [page]
        add_text WHICH
        cmp     qword [rsp], 2
        jb      fail
        mov     rdi, [rsp + 16]
        mov     esi, TO_READ
        call    ledger_open             ; a broken chain stops here

        xor     r12d, r12d              ; what all of them have cost
        lea     rbx, [MARKS]
.cost:  mov     al, [rbx]
        inc     rbx
        test    al, al
        jz      .say
        call    ledger_sum
        add     r12, rdx
        jmp     .cost

.say:   lea     rdi, [page]
        mov     rax, [ledger_lines]
        call    put_number
        add_text ENTRIES
        mov     rax, r12
        call    put_number
        add_text SPENT
        lea     rbx, [MARKS]
.mark:  mov     al, [rbx]
        test    al, al
        jz      .end
        push    rdi
        call    ledger_sum
        pop     rdi
        test    rax, rax
        jz      .next
        push    rax
        add_text SPACES
        mov     al, [rbx]
        stosb
        add_char ' '
        pop     rax
        mov     ecx, 3
        call    put_columns
        add_char 10
.next:  inc     rbx
        jmp     .mark
.end:   call    say
        xor     edi, edi
        linux   exit
