; Every promise of the method that a program can check.
;
;     build/promises
;
; The life of the golden ledger is in the Makefile: make test

%define BODY    8                       ; a body is a number, and small is better
%define TRIALS  1
%include "sis/sis.asm"
%include "sis/stub.asm"

%macro promise 1                        ; the last two things were equal,
        je      %%kept                  ; or we stop here
        text %%name, "a broken promise: ", %1
        lea     rdi, [page]
        add_text %%name
        jmp     fail
%%kept:
%endmacro

%macro same_text 2                      ; is this what we have written at `page`?
        text %%right, %1
        mov     rcx, rdi
        lea     rdi, [page]
        sub     rcx, rdi
        cmp     rcx, %%right.size
        promise %2
        lea     rsi, [%%right]
        repe    cmpsb
        promise %2
%endmacro

text PURPOSE, "be small"
text ONE_LESS, "one less"

section .rodata
align 8
INVARIANTS:
        dq      0
MEASURES:
        dq      size_of_it, 1.0
        dq      0
DOUBT:  dq      0.0
LEAST:  dq      0.0
QUARTER: dq     0.25
SMALL:  dq      -0.0625

section .text

inside: mov     eax, 1
        ret

suppose:
        add_text ONE_LESS
        ret

build:  dec     qword [child]
        ret

size_of_it:
        cvtsi2sd xmm0, qword [rdi]
        ret

global _start
_start: mov     qword [dice], 0
        call    rng_next
        mov     rdx, 0xE220A8397B1DCDAF
        cmp     rax, rdx
        promise "the dice are the same everywhere"

        lea     rdi, [page]
        text ABC, "abc"
        lea     rsi, [ABC]
        mov     edx, ABC.size
        mov     ecx, 64
        call    digest
        same_text "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", \
                "the digest of three letters"
        lea     rdi, [why]              ; five hundred letters: many blocks
        mov     al, 'a'
        mov     ecx, 500
        rep     stosb
        lea     rdi, [page]
        lea     rsi, [why]
        mov     edx, 500
        mov     ecx, 64
        call    digest
        same_text "69206a472a1f384259f2c387211f123d3cb308ec3c29c9892333814c3ebeba22", \
                "the digest of five hundred letters"

        lea     rdi, [page]
        movsd   xmm0, [QUARTER]
        mov     ecx, 6
        call    put_signed
        movsd   xmm0, [SMALL]
        mov     ecx, 3
        call    put_real
        mov     eax, 7
        mov     ecx, 4
        call    put_columns
        same_text "+0.250000-0.062   7", "numbers are written in one way"

        mov     qword [body], 10        ; a life of two improvements
        mov     qword [units], 7
        mov     qword [reserve], 3
        call    ledger_new
        call    begin
        call    run
        cmp     qword [body], 8
        promise "a sound judge lets good children in"
        cmp     qword [units], 3
        promise "the reserve is never spent by the loop"
%rep 2
        lea     rsi, [ONE_LESS]
        mov     ecx, ONE_LESS.size
        call    back
        cmp     eax, 1
        promise "nothing that enters is beyond recall"
%endrep
        cmp     qword [body], 10
        promise "the way back ends at the beginning"
        lea     rsi, [ONE_LESS]
        mov     ecx, ONE_LESS.size
        call    back
        cmp     eax, 0
        promise "and there is nothing before it"
        mov     al, '+'
        call    ledger_sum
        cmp     rax, 2
        promise "two came in"
        mov     al, '<'
        call    ledger_sum
        cmp     rax, 2
        promise "and two went back"

        call    ledger_check
        cmp     rax, -1
        promise "the chain is intact"
        mov     rdi, [ledger_start]     ; a small lie in entry 2
        mov     ecx, 2
.line:  cmp     byte [rdi], 10
        lea     rdi, [rdi + 1]
        jne     .line
        dec     ecx
        jnz     .line
        xor     byte [rdi + 3], 1
        call    ledger_check
        cmp     rax, 2
        promise "one altered byte breaks the chain"

        call    histories
        push    rax
        cmp     eax, 0
        setne   al
        cmp     al, 1
        promise "every history of the stub is safe"
        lea     rdi, [page]
        pop     rax
        call    put_number
        text SAFE, " states of the stub visited, all safe", 10, \
                "all the promises are kept", 10
        add_text SAFE
        call    say
        xor     edi, edi
        linux   exit

; The stub is so small that we do not test it: we try everything. Follow every
; possible history of a device whose newcomers may be sound or broken, with the
; power failing at any moment. eax = how many states it can be in, or 0 if a
; promise can be broken. A state is a number from 0 to 63,
;
;   bit 5: the slot that runs   bits 4, 3: sound slots   bits 2, 1: chances
;   bit 0: the good slot
;
; so a set of them is one register.

section .bss
stub:   resb    2

section .text
histories:
        push    rbx
        push    r12
        push    r13
        push    r14
        mov     r12d, 1 << 0b001000     ; still to visit: slot 0 good, sound, running
        xor     r13d, r13d              ; visited
        xor     r14d, r14d              ; how many
.next:  bsf     rbx, r12
        jz      .done
        bts     r13, rbx
        inc     r14d
        ; promise 1: the slot marked good always holds a sound body
        call    .here
        movzx   eax, byte [rdi]
        bt      r8d, eax
        jnc     .broken
        ; promise 2: if nobody says that all is well, the fourth start at the
        ; latest runs a sound body again
%rep 4
        call    stub_start
%endrep
        bt      r8d, eax
        jnc     .broken

        call    .here                   ; the power fails, or the device restarts
        call    stub_start
        mov     r9d, eax
        call    .visit
        call    .here
        bt      r8d, r9d                ; a sound body that is running may say
        jnc     .newcomer               ; that all is well
        mov     esi, r9d
        call    stub_keep
        call    .visit
.newcomer:                              ; somebody writes a newcomer in the idle
        call    .here                   ; slot, but only while the good body is
        cmp     [rdi], r9b              ; the one that runs
        jne     .next
        cmp     byte [rdi + 1], 0
        jne     .next
        mov     esi, 3
        call    stub_offer
        movzx   ecx, byte [rdi]
        xor     ecx, 1
        bts     r8d, ecx                ; sound
        call    .visit
        btr     r8d, ecx                ; or broken
        call    .visit
        jmp     .next
.broken:
        xor     r14d, r14d
.done:  mov     eax, r14d
        pop     r14
        pop     r13
        pop     r12
        pop     rbx
        ret

.here:  lea     rdi, [stub]             ; the device in state rbx:
        mov     eax, ebx
        and     eax, 1
        mov     [rdi], al               ; its two bytes,
        mov     eax, ebx
        shr     eax, 1
        and     eax, 3
        mov     [rdi + 1], al
        mov     r8d, ebx
        shr     r8d, 3
        and     r8d, 3                  ; its sound slots
        mov     r9d, ebx
        shr     r9d, 5                  ; and the one that runs
        ret

.visit: movzx   eax, byte [rdi + 1]     ; the state it is in now has to be visited,
        lea     edx, [r9 * 4]
        or      edx, r8d
        lea     eax, [rax + rdx * 4]
        movzx   edx, byte [rdi]
        lea     eax, [rdx + rax * 2]
        bts     r12, rax
        mov     rax, r13                ; unless it has been
        not     rax
        and     r12, rax
        ret
