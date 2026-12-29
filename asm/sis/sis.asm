; Self Improving Software: the smallest complete implementation.
; The method is described in the book "Self Improving Software" by David Vivancos.
;
; x86-64, Linux, NASM, and no libraries. The program that includes this file
; has to say, with these names:
;
;   BODY            how many bytes a body has
;   TRIALS          paired observations of each measure
;   DOUBT, LEAST    standard errors to clear, and the smallest gain worth having
;   PURPOSE         why the software exists, a text
;   INVARIANTS      what may never break: a function, a name and its size, ... 0
;   MEASURES        what may get better: a function and its weight, ... 0
;   inside          the boundary: eax = 0 if this child may not even be judged
;   suppose         the maker writes its idea at rdi, up to 400 plain letters,
;                   and leaves rdi after them
;   build           and changes `child`, that begins as a copy of `body`
;
; A routine may change rax, rcx, rdx, rsi, rdi, r8 to r11 and the xmm.
; It gives back rbx, rbp and r12 to r15 as they were.

bits 64
default rel

%include "sis/text.asm"
%include "sis/linux.asm"
%include "sis/rng.asm"
%include "sis/sha256.asm"
%include "sis/ledger.asm"
%include "sis/judge.asm"
%include "sis/loop.asm"
