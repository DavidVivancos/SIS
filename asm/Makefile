# Self Improving Software, in Assembly for x86-64 Linux. It needs nasm and ld.
#
#     make            all the programs, in build/
#     make test       every promise that a program can check

PROGRAMS = hello hello_loop sine verify promises
GOLDEN   = ../golden/hello.ledger

all: $(PROGRAMS:%=build/%)

build/hello: hello.asm
	@mkdir -p build
	nasm -f bin -o $@ $<
	chmod +x $@

build/%: %.asm sis/*.asm
	@mkdir -p build
	nasm -f elf64 -o $@.o $<
	ld -o $@ $@.o

test: all
	build/promises
	@rm -rf build/life && mkdir build/life
	build/hello_loop build/life 300 > build/life/log
	build/hello_loop build/life 500 > build/life/log
	cmp build/life/ledger $(GOLDEN)
	@printf 'hello, wokld' > build/life/body
	! build/hello_loop build/life 1
	@sed '100s/-/+/' $(GOLDEN) > build/life/false
	! build/verify build/life/false
	@cp build/hello build/life/
	cd build/life && ./hello 9000
	test `cmp -l build/hello build/life/hello | wc -l` -le 12
	@echo "and the golden life repeats itself"

clean:
	rm -rf build

.PHONY: all test clean
