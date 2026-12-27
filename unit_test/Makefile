# the library with the memory checker needs this runtime, see also asan_run.sh
ASAN_RUNTIME = $(firstword $(wildcard /usr/lib/x86_64-linux-gnu/libasan.s*0.0))
ASAN_LIB_DIR = asan_lib
HARD_FILTER =

all: run

compile:
	@echo ">> Compiling JNI Stubs..."
	@mkdir -p com/zoffcc/applications/trifa
	javac -encoding UTF-8 com/zoffcc/applications/trifa/*.java
	@echo ">> Compiling Unit Test files..."
	javac -encoding UTF-8 -cp "." JniToxcoreUnitTest.java HardTests.java Test*.java

run: compile
	@echo ">> Running Unit Tests..."
	java -cp "." -Djava.library.path=../resources/common JniToxcoreUnitTest

hard: compile
	@echo ">> Running Hard Unit Tests..."
	@rm -rf hard_test_output
	java -cp "." -Djava.library.path=../resources/common HardTests $(HARD_FILTER)

hard_asan: compile
	@echo ">> Running Hard Unit Tests with the memory checker..."
	@test -n "$(ASAN_RUNTIME)" || (echo "libasan is missing, install the package libasan8"; exit 1)
	@rm -rf hard_test_output
	@mkdir -p $(ASAN_LIB_DIR)
	cp ../resources/common/libjni-c-toxcore.so__ASAN $(ASAN_LIB_DIR)/libjni-c-toxcore.so
	ASAN_OPTIONS="halt_on_error=false,detect_leaks=0" LD_PRELOAD="$(ASAN_RUNTIME)" \
		java -cp "." -Djava.library.path=$(ASAN_LIB_DIR) HardTests $(HARD_FILTER)

clean:
	@echo ">> Cleaning up..."
	rm -rf com/zoffcc/applications/trifa/*.class
	rm -f *.class
	rm -rf hard_test_output $(ASAN_LIB_DIR)
