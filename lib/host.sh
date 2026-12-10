# Sourced by the build scripts: what this host is called in a release asset's
# name, and how its tools are spelled. Git Bash on a Windows runner reports
# msys and wants ';' between classpath entries and the .cmd/.exe suffixes.

: "${GRAALVM_HOME:?set GRAALVM_HOME to a GraalVM CE 21 install}"

# MARCH, when set, is the instruction set an image is built for (native-image
# -march). Unset, native-image's default holds, which on amd64 is x86-64-v3:
# a CPU without AVX2, BMI2 or FMA -- an older one, or a VM hiding them --
# refuses that image at startup, so a release builds an x86-64-v1 one beside
# it.

case "$(uname -s)" in
Linux) host_os=linux ;;
Darwin) host_os=darwin ;;
MINGW* | MSYS* | CYGWIN*) host_os=windows ;;
*) echo "unsupported host $(uname -s)" >&2 && exit 1 ;;
esac

case "$(uname -m)" in
x86_64 | amd64) host_arch=amd64 ;;
aarch64 | arm64) host_arch=arm64 ;;
*) echo "unsupported architecture $(uname -m)" >&2 && exit 1 ;;
esac

if [ "$host_os" = windows ]; then
	# Every path these scripts pass is already a Windows one (abspath), and
	# Git Bash's own rewriting of whatever looks like a POSIX path list split
	# a classpath at D:'s colon.
	export MSYS_NO_PATHCONV=1 MSYS2_ARG_CONV_EXCL='*'
	cp_sep=';'
	exe=.exe
	native_image=$GRAALVM_HOME/bin/native-image.cmd
else
	cp_sep=':'
	exe=
	native_image=$GRAALVM_HOME/bin/native-image
fi
jar=$GRAALVM_HOME/bin/jar$exe
java=$GRAALVM_HOME/bin/java$exe

# abspath is dir as an absolute path the GraalVM tools can read: on Windows
# a drive path (D:/a/...), which a native program takes where Git Bash's
# /d/a/... would not survive inside an argument like -H:Foo=/d/a/....
abspath() {
	if [ "$host_os" = windows ]; then
		(cd "$1" && pwd -W)
	else
		(cd "$1" && pwd)
	fi
}

# classpath joins its arguments with the host's separator.
classpath() {
	local IFS=$cp_sep
	echo "$*"
}
