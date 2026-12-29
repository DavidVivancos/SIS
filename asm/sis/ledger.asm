; The ledger: one line per attempt, append only, chained by hash.
;
;   n <tab> mark <tab> parent <tab> child <tab> gain <tab> cost <tab> why <tab> link
;
; The link is the digest of the link before, an end of line, and this line. In
; memory, as in the file, those three things are already together:
;
;   ...... link <newline> n <tab> mark <tab> ...... why <tab> link <newline>
;          |----------- what the new link is made of --|
;
; The format is the one of python/sis/ledger.py: every version shares it.

%define NAME    12                      ; digits of the name of a body
%define LINK    16                      ; digits of a link

section .bss
alignb 8
ledger_start:   resq 1
ledger_end:     resq 1                  ; where the next line will begin
ledger_lines:   resq 1                  ; how many there are
ledger_file:    resq 1                  ; 0: only in memory
ledger_alive:   resb NAME               ; the body that should be alive now
mark:           resb 1                  ; what we are going to write down
parent:         resb NAME
newborn:        resb NAME
alignb 8
gain:           resq 1
cost:           resq 1
why:            resb 512
why_end:        resq 1
check:          resb LINK

section .rodata
NOBODY: times NAME db '-'
text NO_LINK, "0000000000000000", 10
text BROKEN, "ledger broken at entry "
text UNREAD, "the ledger cannot be read"
text UNWRITTEN, "the ledger cannot be written"

section .text

; An empty ledger, only in memory.
ledger_new:
        mov     esi, 1 << 30            ; twelve million lines
        call    room
        mov     rdi, rax
        add_text NO_LINK
        mov     [ledger_start], rdi
        mov     [ledger_end], rdi
        mov     qword [ledger_lines], 0
        mov     qword [ledger_file], 0
        ret

; Open a ledger, or start one. A broken chain is an error, not a warning.
; rdi = its place, esi = the way to open it.
ledger_open:
        push    rdi
        push    rsi
        call    ledger_new
        pop     rsi
        pop     rdi
        mov     edx, 0644o
        linux   open
        cmp     eax, -2                 ; there is no such file
        je      .empty
        test    eax, eax
        js      .hidden
        mov     [ledger_file], rax
        mov     edi, eax
        mov     rsi, [ledger_start]
        mov     edx, (1 << 30) - 4096
        call    read_file
        test    rax, rax
        js      .hidden
        mov     rdi, [ledger_start]
        add     rdi, (1 << 30) - 4096
        sub     rdi, rax
        mov     [ledger_end], rdi
        call    ledger_check
        test    rax, rax
        jns     .broken
.empty: ret
.hidden:
        lea     rdi, [page]
        add_text UNREAD
        jmp     fail
.broken:
        push    rax
        lea     rdi, [page]
        add_text BROKEN
        pop     rax
        call    put_number
        jmp     fail

; Recompute every link. One altered byte breaks the chain.
; rax = the first entry that is broken, or -1.
ledger_check:
        push    rbx
        push    r12
        push    r13
        push    r14
        mov     rbx, [ledger_start]
        xor     r12d, r12d
.line:  cmp     rbx, [ledger_end]
        jae     .intact
        mov     rdi, rbx                ; where does the line end?
        mov     rcx, [ledger_end]
        sub     rcx, rbx
        mov     al, 10
        repne   scasb
        jne     .broken
        mov     r14, rdi
        lea     r13, [rdi - LINK - 2]   ; the tab before the link
        cmp     r13, rbx
        jb      .broken
        cmp     byte [r13], 9
        jne     .broken
        lea     rsi, [rbx - LINK - 1]
        mov     rdx, r13
        sub     rdx, rsi
        lea     rdi, [check]
        mov     ecx, LINK
        call    digest
        lea     rsi, [check]
        lea     rdi, [r13 + 1]
        mov     ecx, LINK
        repe    cmpsb
        jne     .broken
        mov     rdi, rbx
        call    ledger_who
        inc     r12
        mov     rbx, r14
        jmp     .line
.intact:
        mov     [ledger_lines], r12
        mov     r12, -1
.broken:
        mov     rax, r12
        pop     r14
        pop     r13
        pop     r12
        pop     rbx
        ret

; Who is alive after the line at rdi?
ledger_who:
        mov     ecx, 1
        call    field
        cmp     byte [rdi], '='
        je      .new
        cmp     byte [rdi], '+'
        je      .new
        cmp     byte [rdi], '<'
        jne     .same
.new:   mov     ecx, 2
        call    field
        mov     rsi, rdi
        lea     rdi, [ledger_alive]
        mov     ecx, NAME
        rep     movsb
.same:  ret

; Goes ecx fields to the right in the line at rdi.
field:  cmp     byte [rdi], 9
        lea     rdi, [rdi + 1]
        jne     field
        dec     ecx
        jnz     field
        ret

; The past seeds the future: any loop can be replayed from here.
ledger_seed:
        mov     rsi, [ledger_end]
        sub     rsi, LINK + 1
        mov     ecx, LINK
.digit: movzx   edx, byte [rsi]
        inc     rsi
        sub     edx, '0'
        cmp     edx, 9
        jbe     .add
        sub     edx, 'a' - '0' - 10
.add:   shl     rax, 4
        or      rax, rdx
        dec     ecx
        jnz     .digit
        mov     [dice], rax
        ret

; Write one attempt down: what happened to which child of which parent.
; It takes the mark, the names, the gain, the cost and the why from memory.
remember:
        push    rbx
        mov     rbx, [ledger_end]
        mov     rdi, rbx
        mov     rax, [ledger_lines]
        call    put_number
        add_char 9
        mov     al, [mark]
        stosb
        add_char 9
        lea     rsi, [parent]
        mov     ecx, NAME
        rep     movsb
        add_char 9
        lea     rsi, [newborn]
        mov     ecx, NAME
        rep     movsb
        add_char 9
        movsd   xmm0, [gain]
        mov     ecx, 6
        call    put_signed
        add_char 9
        mov     rax, [cost]
        call    put_number
        add_char 9
        lea     rsi, [why]
        mov     rcx, [why_end]
        sub     rcx, rsi
        rep     movsb
        push    rdi
        lea     rsi, [rbx - LINK - 1]
        mov     rdx, rdi
        sub     rdx, rsi
        inc     rdi
        mov     ecx, LINK
        call    digest
        pop     rax
        mov     byte [rax], 9
        add_char 10
        mov     [ledger_end], rdi
        inc     qword [ledger_lines]

        mov     rdx, rdi
        mov     rdi, [ledger_file]
        test    rdi, rdi
        jz      .who
        mov     rsi, rbx
        sub     rdx, rbx
        linux   write
        cmp     rax, rdx
        jne     .lost
.who:   mov     rdi, rbx
        call    ledger_who
        pop     rbx
        ret
.lost:  lea     rdi, [page]
        add_text UNWRITTEN
        jmp     fail

; How many lines have this mark, and what have they cost? al = the mark;
; rax = how many, rdx = the cost of all of them.
ledger_sum:
        push    rbx
        push    r12
        push    r13
        push    r14
        mov     r14b, al
        mov     rbx, [ledger_start]
        xor     r12d, r12d
        xor     r13d, r13d
.line:  cmp     rbx, [ledger_end]
        jae     .done
        mov     rdi, rbx
        mov     ecx, 1
        call    field
        cmp     [rdi], r14b
        jne     .next
        inc     r12
        mov     ecx, 4
        call    field
        mov     rsi, rdi
        call    read_number
        add     r13, rax
.next:  cmp     byte [rbx], 10
        lea     rbx, [rbx + 1]
        jne     .next
        jmp     .line
.done:  mov     rax, r12
        mov     rdx, r13
        pop     r14
        pop     r13
        pop     r12
        pop     rbx
        ret
