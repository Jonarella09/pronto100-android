#ifndef UTILS_H
#define UTILS_H
#include "magigen.h"
#include <stddef.h>
#include <stdint.h>

int32_t ConvertColourCorrectionValue(int32_t nColourCorrection);
void    mc_strncpy(char dest[], const char *source, const size_t num_bytes);
int32_t CalculatePrintHeadPower_YMC(PSETTINGS psettings);

// Takes in a printer model number that is part of the enum
// of printer models and returns a string of the enum value.
char* DecodePrinterModel(int model);

#endif
