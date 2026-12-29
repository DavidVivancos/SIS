; The programs say what happens. The book says why.

text WHY, 10, "Why? Section "
text BOOK, " of the book: https://sisloop.com", 10

%macro reason 1                         ; reason "2.6": the last line of every
        add_text WHY                    ; experiment, and the end
        text %%section, %1
        add_text %%section
        add_text BOOK
        call    say
        xor     edi, edi
        linux   exit
%endmacro
