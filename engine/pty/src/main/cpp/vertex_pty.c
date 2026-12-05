#define _GNU_SOURCE

#include <jni.h>
#include <unistd.h>
#include <fcntl.h>
#include <termios.h>
#include <stdlib.h>
#include <sys/ioctl.h>
#include <sys/wait.h>
#include <sys/syscall.h>
#include <sys/types.h>
#include <signal.h>
#include <string.h>
#include <errno.h>
#include <limits.h>
#include <stdint.h>
#include <stdio.h>
#include <android/log.h>

#ifndef __NR_pidfd_send_signal
#define __NR_pidfd_send_signal 424
#endif
#ifndef __NR_pidfd_open
#define __NR_pidfd_open 434
#endif
#ifndef __NR_close_range
#define __NR_close_range 436
#endif

static void throw_java_exception(JNIEnv *env, const char *class_name, const char *msg) {
    jclass cls = (*env)->FindClass(env, class_name);
    if (cls != NULL) {
        (*env)->ThrowNew(env, cls, msg);
        (*env)->DeleteLocalRef(env, cls);
    }
}

static void throw_io_exception(JNIEnv *env, const char *msg) {
    throw_java_exception(env, "java/io/IOException", msg);
}

static void throw_for_errno(JNIEnv *env, const char *path, int err) {
    const char *msg = strerror(err);
    if (msg == NULL) msg = "unknown error";
    char full[512];
    if (err == ENOENT) {
        snprintf(full, sizeof(full), "%s: %s", path, msg);
        throw_java_exception(env, "java/io/FileNotFoundException", full);
    } else if (err == EACCES || err == EPERM) {
        snprintf(full, sizeof(full), "%s: %s", path, msg);
        throw_java_exception(env, "java/lang/SecurityException", full);
    } else if (err == ENOEXEC) {
        snprintf(full, sizeof(full), "exec format error: %s", path);
        throw_io_exception(env, full);
    } else {
        snprintf(full, sizeof(full), "%s: %s", path, msg);
        throw_io_exception(env, full);
    }
}

static long sys_pidfd_open(pid_t pid, unsigned int flags) {
    return syscall(__NR_pidfd_open, pid, flags);
}

static long sys_pidfd_send_signal(int pidfd, int sig, siginfo_t *info, unsigned int flags) {
    return syscall(__NR_pidfd_send_signal, pidfd, sig, info, flags);
}

static long sys_close_range(unsigned int first, unsigned int last, unsigned int flags) {
    return syscall(__NR_close_range, first, last, flags);
}

static char **copy_string_array(JNIEnv *env, jobjectArray arr, int *out_count) {
    jsize count = (*env)->GetArrayLength(env, arr);
    char **result = (char **) calloc((size_t) count + 1, sizeof(char *));
    if (result == NULL) return NULL;
    for (jsize i = 0; i < count; i++) {
        jstring s = (jstring) (*env)->GetObjectArrayElement(env, arr, i);
        if (s == NULL) {
            result[i] = NULL;
            continue;
        }
        const char *utf = (*env)->GetStringUTFChars(env, s, NULL);
        if (utf == NULL) {
            (*env)->DeleteLocalRef(env, s);
            for (jsize j = 0; j < i; j++) free(result[j]);
            free(result);
            return NULL;
        }
        result[i] = strdup(utf);
        (*env)->ReleaseStringUTFChars(env, s, utf);
        (*env)->DeleteLocalRef(env, s);
    }
    result[count] = NULL;
    *out_count = (int) count;
    return result;
}

static void free_string_array(char **arr) {
    if (arr == NULL) return;
    for (int i = 0; arr[i] != NULL; i++) free(arr[i]);
    free(arr);
}

static ssize_t read_full(int fd, void *buf, size_t count) {
    uint8_t *p = (uint8_t *) buf;
    size_t total = 0;
    while (total < count) {
        ssize_t n = read(fd, p + total, count - total);
        if (n == 0) return (ssize_t) total;
        if (n < 0) {
            if (errno == EINTR) continue;
            return -1;
        }
        total += (size_t) n;
    }
    return (ssize_t) total;
}

JNIEXPORT jlong JNICALL
Java_com_vertex_terminal_engine_pty_internal_NativePty_nativeSpawn(
        JNIEnv *env, jobject thiz,
        jstring execPath, jobjectArray argvArr, jobjectArray envpArr,
        jstring cwdStr, jint rows, jint cols,
        jintArray outPidFd, jintArray outMasterFd) {
    (void) thiz;

    const char *exec_path_c = (*env)->GetStringUTFChars(env, execPath, NULL);
    const char *cwd_c = (*env)->GetStringUTFChars(env, cwdStr, NULL);
    if (exec_path_c == NULL || cwd_c == NULL) {
        if (exec_path_c) (*env)->ReleaseStringUTFChars(env, execPath, exec_path_c);
        if (cwd_c) (*env)->ReleaseStringUTFChars(env, cwdStr, cwd_c);
        throw_io_exception(env, "failed to read string arguments");
        return -1;
    }

    int argc = 0;
    char **argv = copy_string_array(env, argvArr, &argc);
    int envc = 0;
    char **envp = copy_string_array(env, envpArr, &envc);
    if (argv == NULL || envp == NULL) {
        free_string_array(argv);
        free_string_array(envp);
        (*env)->ReleaseStringUTFChars(env, execPath, exec_path_c);
        (*env)->ReleaseStringUTFChars(env, cwdStr, cwd_c);
        throw_io_exception(env, "out of memory");
        return -1;
    }

    int master_fd = posix_openpt(O_RDWR | O_NOCTTY | O_CLOEXEC);
    if (master_fd < 0) {
        int err = errno;
        free_string_array(argv);
        free_string_array(envp);
        (*env)->ReleaseStringUTFChars(env, execPath, exec_path_c);
        (*env)->ReleaseStringUTFChars(env, cwdStr, cwd_c);
        throw_for_errno(env, "posix_openpt", err);
        return -1;
    }

    if (grantpt(master_fd) != 0 || unlockpt(master_fd) != 0) {
        int err = errno;
        close(master_fd);
        free_string_array(argv);
        free_string_array(envp);
        (*env)->ReleaseStringUTFChars(env, execPath, exec_path_c);
        (*env)->ReleaseStringUTFChars(env, cwdStr, cwd_c);
        throw_for_errno(env, "grantpt/unlockpt", err);
        return -1;
    }

    char slave_path[PATH_MAX];
    if (ptsname_r(master_fd, slave_path, sizeof(slave_path)) != 0) {
        int err = errno;
        close(master_fd);
        free_string_array(argv);
        free_string_array(envp);
        (*env)->ReleaseStringUTFChars(env, execPath, exec_path_c);
        (*env)->ReleaseStringUTFChars(env, cwdStr, cwd_c);
        throw_for_errno(env, "ptsname_r", err);
        return -1;
    }

    struct winsize ws;
    ws.ws_row = (unsigned short) rows;
    ws.ws_col = (unsigned short) cols;
    ws.ws_xpixel = 0;
    ws.ws_ypixel = 0;
    if (ioctl(master_fd, TIOCSWINSZ, &ws) != 0) {
        int err = errno;
        close(master_fd);
        free_string_array(argv);
        free_string_array(envp);
        (*env)->ReleaseStringUTFChars(env, execPath, exec_path_c);
        (*env)->ReleaseStringUTFChars(env, cwdStr, cwd_c);
        throw_for_errno(env, "TIOCSWINSZ", err);
        return -1;
    }

    struct termios tios;
    if (tcgetattr(master_fd, &tios) == 0) {
        tios.c_iflag |= IUTF8;
        tios.c_cc[VERASE] = '\177';
        tcsetattr(master_fd, TCSANOW, &tios);
    }

    int status_pipe[2];
    if (pipe2(status_pipe, O_CLOEXEC) != 0) {
        int err = errno;
        close(master_fd);
        free_string_array(argv);
        free_string_array(envp);
        (*env)->ReleaseStringUTFChars(env, execPath, exec_path_c);
        (*env)->ReleaseStringUTFChars(env, cwdStr, cwd_c);
        throw_for_errno(env, "pipe2", err);
        return -1;
    }

    pid_t pid = fork();
    if (pid < 0) {
        int err = errno;
        close(status_pipe[0]);
        close(status_pipe[1]);
        close(master_fd);
        free_string_array(argv);
        free_string_array(envp);
        (*env)->ReleaseStringUTFChars(env, execPath, exec_path_c);
        (*env)->ReleaseStringUTFChars(env, cwdStr, cwd_c);
        throw_for_errno(env, "fork", err);
        return -1;
    }

    if (pid == 0) {
        close(status_pipe[0]);

        for (int sig = 1; sig < NSIG; sig++) {
            struct sigaction sa;
            memset(&sa, 0, sizeof(sa));
            sa.sa_handler = SIG_DFL;
            sigaction(sig, &sa, NULL);
        }
        sigset_t empty;
        sigemptyset(&empty);
        sigprocmask(SIG_SETMASK, &empty, NULL);

        if (setsid() < 0) {
            int err = errno;
            (void) write(status_pipe[1], &err, sizeof(err));
            _exit(127);
        }

        int slave_fd = open(slave_path, O_RDWR | O_NOCTTY);
        if (slave_fd < 0) {
            int err = errno;
            (void) write(status_pipe[1], &err, sizeof(err));
            _exit(127);
        }

        if (ioctl(slave_fd, TIOCSCTTY, 0) < 0) {
            int err = errno;
            (void) write(status_pipe[1], &err, sizeof(err));
            _exit(127);
        }

        if (dup2(slave_fd, STDIN_FILENO) < 0 ||
            dup2(slave_fd, STDOUT_FILENO) < 0 ||
            dup2(slave_fd, STDERR_FILENO) < 0) {
            int err = errno;
            (void) write(status_pipe[1], &err, sizeof(err));
            _exit(127);
        }

        if (slave_fd > STDERR_FILENO) close(slave_fd);
        close(master_fd);

        // Close stray fds but keep status_pipe[1] alive for execve-failure
        // reporting. O_CLOEXEC on status_pipe[1] closes it automatically on a
        // successful execve; we only need it if execve fails below.
        unsigned int sp1 = (unsigned int) status_pipe[1];
        if (sp1 > 3)
            sys_close_range(3, sp1 - 1, 0);
        if (sp1 < UINT_MAX)
            sys_close_range(sp1 + 1, UINT_MAX, 0);

        // chdir failures are non-fatal: a missing cwd is left for the shell
        // to surface in its own startup error path.
        (void) chdir(cwd_c);

        execve(exec_path_c, argv, envp);

        int err = errno;
        (void) write(status_pipe[1], &err, sizeof(err));
        _exit(127);
    }

    close(status_pipe[1]);

    int child_errno = 0;
    ssize_t n = read_full(status_pipe[0], &child_errno, sizeof(child_errno));
    close(status_pipe[0]);

    if (n == (ssize_t) sizeof(child_errno)) {
        close(master_fd);
        int status;
        waitpid(pid, &status, 0);
        free_string_array(argv);
        free_string_array(envp);
        (*env)->ReleaseStringUTFChars(env, execPath, exec_path_c);
        (*env)->ReleaseStringUTFChars(env, cwdStr, cwd_c);
        throw_for_errno(env, exec_path_c, child_errno);
        return -1;
    }

    free_string_array(argv);
    free_string_array(envp);
    (*env)->ReleaseStringUTFChars(env, execPath, exec_path_c);
    (*env)->ReleaseStringUTFChars(env, cwdStr, cwd_c);

    long pidfd_long = sys_pidfd_open(pid, 0);
    int pid_fd = (pidfd_long < 0) ? -1 : (int) pidfd_long;

    jint pidfd_out[1] = { pid_fd };
    jint master_out[1] = { master_fd };
    (*env)->SetIntArrayRegion(env, outPidFd, 0, 1, pidfd_out);
    (*env)->SetIntArrayRegion(env, outMasterFd, 0, 1, master_out);

    return (jlong) pid;
}

JNIEXPORT void JNICALL
Java_com_vertex_terminal_engine_pty_internal_NativePty_nativeSetWindowSize(
        JNIEnv *env, jobject thiz,
        jint masterFd, jint rows, jint cols) {
    (void) thiz;
    struct winsize ws;
    ws.ws_row = (unsigned short) rows;
    ws.ws_col = (unsigned short) cols;
    ws.ws_xpixel = 0;
    ws.ws_ypixel = 0;
    if (ioctl(masterFd, TIOCSWINSZ, &ws) != 0) {
        throw_for_errno(env, "TIOCSWINSZ", errno);
    }
}

JNIEXPORT void JNICALL
Java_com_vertex_terminal_engine_pty_internal_NativePty_nativeSendSignal(
        JNIEnv *env, jobject thiz,
        jint pidFd, jint signal) {
    (void) env;
    (void) thiz;
    if (pidFd < 0) return;
    sys_pidfd_send_signal(pidFd, signal, NULL, 0);
}
