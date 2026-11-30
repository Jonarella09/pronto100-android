/* SPDX-License-Identifier: GPL-2.0-or-later */
/* Android adapter, GPL-2.0-or-later. Injected after stdio has been declared. */
#pragma once
#include <stdio.h>
#include <time.h>
extern FILE *pronto_output;
int pronto_printf(const char *, ...);
int pronto_putchar(int);
#undef stdout
#define stdout pronto_output
#define printf pronto_printf
#define putchar pronto_putchar
