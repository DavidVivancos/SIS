; What a one-megabyte device keeps of the method: two slots, two bytes, and
; these three routines, that are 28 bytes long. The loop itself lives elsewhere.
; rdi is always the place of the two bytes:
;
;   [rdi]           the slot that has proved itself: 0 or 1
;   [rdi + 1]       chances that the newcomer in the other slot has left

section .text

stub_offer:                             ; a new body is in the idle slot, and its
        mov     [rdi + 1], sil          ; seal is correct. sil = its chances
        ret

stub_start:                             ; called at every start: which slot shall
        movzx   eax, byte [rdi]         ; run? eax = this one
        cmp     byte [rdi + 1], 0
        je      .good
        dec     byte [rdi + 1]          ; the chance is spent before the newcomer
        xor     eax, 1                  ; runs, so a crash costs it one
.good:  ret

stub_keep:                              ; called by a body that has done its work
        and     esi, 1                  ; and is well. esi = the slot that runs
        mov     [rdi], si               ; this slot, and no more chances
        ret
stub_size equ   $ - stub_offer
