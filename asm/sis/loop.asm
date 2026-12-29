; The loop: seven movements, always in this order.

section .bss
alignb 8
units:          resq 1                  ; the budget: what is left
reserve:        resq 1                  ; never spent: it pays for the way back
shelf_start:    resq 1                  ; every body that entered, after its name
shelf_end:      resq 1

section .rodata
text STRANGER, "this is not the body that the ledger knows"
text OUTSIDE, " left the boundary"
align 16
MINUS:   dq     0x8000000000000000, 0
MILLION: dq     1.0e6

section .text

; Bodies are known by their content. rsi = a body, rdi = where its name goes.
name_body:
        mov     edx, BODY
        mov     ecx, NAME
        jmp     digest

; The first entry of an empty ledger says why the software exists. A ledger
; that exists already has to know this body.
begin:  mov     esi, 1 << 28
        call    room
        mov     [shelf_start], rax
        mov     [shelf_end], rax
        lea     rsi, [body]
        lea     rdi, [newborn]
        call    name_body
        call    shelf_keep
        cmp     qword [ledger_lines], 0
        jne     .known
        mov     byte [mark], '='
        mov     qword [gain], 0
        mov     qword [cost], 0
        lea     rsi, [NOBODY]
        lea     rdi, [parent]
        mov     ecx, NAME
        rep     movsb
        lea     rdi, [why]
        add_text PURPOSE
        mov     [why_end], rdi
        jmp     remember
.known: lea     rsi, [newborn]
        lea     rdi, [ledger_alive]
        mov     ecx, NAME
        repe    cmpsb
        jne     .stranger               ; somebody touched it
        ret
.stranger:
        lea     rdi, [page]
        add_text STRANGER
        jmp     fail

; One turn. eax = 0 when it is time to rest.
cycle:  mov     rax, [units]
        cmp     rax, [reserve]
        jg      .awake
        xor     eax, eax                ; stasis
        ret
.awake: call    ledger_seed
        lea     rsi, [body]
        lea     rdi, [parent]
        call    name_body
        ; 1 sense, 2 diagnose: here there is only one place to look
        lea     rdi, [why]
        call    suppose                 ; 3 suppose
        mov     [why_end], rdi
        lea     rsi, [body]
        lea     rdi, [child]
        mov     ecx, BODY
        rep     movsb
        call    build                   ; 4 build
        lea     rsi, [child]
        lea     rdi, [newborn]
        call    name_body
        call    inside
        test    eax, eax
        jz      .outside
        call    challenge               ; 5 challenge
        jmp     .decide
.outside:
        mov     byte [mark], '!'
        mov     qword [gain], 0
        mov     qword [cost], 0
        mov     rdi, [why_end]
        add_text OUTSIDE
        mov     [why_end], rdi
.decide:
        inc     qword [cost]            ; the price of the idea
        mov     rax, [cost]
        sub     [units], rax
        cmp     byte [mark], '+'        ; 6 decide
        jne     .write
        lea     rsi, [child]
        lea     rdi, [body]
        mov     ecx, BODY
        rep     movsb
        call    shelf_keep
.write: call    remember                ; 7 remember
        mov     eax, 1
        ret

run:    call    cycle
        test    eax, eax
        jnz     run
        ret

; Put the body on the shelf, after its name.
shelf_keep:
        mov     rdi, [shelf_end]
        lea     rsi, [newborn]
        mov     ecx, NAME
        rep     movsb
        lea     rsi, [body]
        mov     ecx, BODY
        rep     movsb
        mov     [shelf_end], rdi
        ret

; The way back: return to the parent of the current body. rsi = why,
; ecx = its size. eax = 0 if there is no way.
back:   push    rbx
        lea     rdi, [why]
        rep     movsb
        mov     [why_end], rdi
        lea     rsi, [body]
        lea     rdi, [parent]           ; now the child is the one that leaves
        call    name_body
        mov     rbx, [ledger_end]
.line:  cmp     rbx, [ledger_start]     ; who made it? From the last line
        jbe     .none                   ; to the first
.char:  dec     rbx
        cmp     byte [rbx - 1], 10
        jne     .char
        mov     rdi, rbx
        mov     ecx, 1
        call    field
        cmp     byte [rdi], '+'
        jne     .line
        mov     ecx, 2
        call    field
        lea     rsi, [parent]
        mov     ecx, NAME
        repe    cmpsb
        jne     .line

        inc     rdi                     ; the gain, that we lose again
        mov     al, [rdi]
        lea     rsi, [rdi + 1]
        push    rax
        call    read_number
        imul    rcx, rax, 1000000
        inc     rsi
        push    rcx
        call    read_number
        pop     rcx
        add     rax, rcx
        cvtsi2sd xmm0, rax
        divsd   xmm0, [MILLION]
        pop     rax
        cmp     al, '-'
        je      .lost
        xorpd   xmm0, [MINUS]
.lost:  movsd   [gain], xmm0

        mov     rdi, rbx                ; the name of its parent
        mov     ecx, 2
        call    field
        mov     rsi, rdi
        lea     rdi, [newborn]
        mov     ecx, NAME
        rep     movsb
        mov     rax, [shelf_start]
.look:  cmp     rax, [shelf_end]
        jae     .none                   ; it was not kept
        mov     rsi, rax
        lea     rdi, [newborn]
        mov     ecx, NAME
        repe    cmpsb
        je      .found
        add     rax, NAME + BODY
        jmp     .look
.found: lea     rsi, [rax + NAME]
        lea     rdi, [body]
        mov     ecx, BODY
        rep     movsb
        dec     qword [units]           ; from the reserve
        mov     qword [cost], 1
        mov     byte [mark], '<'
        call    remember
        mov     eax, 1
        pop     rbx
        ret
.none:  xor     eax, eax                ; born this way
        pop     rbx
        ret
