#ifndef __COMMAND_HELPER_H__
#define __COMMAND_HELPER_H__

#include "crc32.h"
#include "debug_utils.h"
#include "magigen.h"
#include <string.h>

typedef enum {
    FRONT_AREA1,
    FRONT_AREA2,
    FRONT_HOLE1,
    FRONT_HOLE2,
    BACK_AREA1,
    BACK_AREA2,
    BACK_HOLE1,
    BACK_HOLE2,
} AREA_HOLE_ID;

bool AreaHoleActive(struct settings_ *settings,
                    AREA_HOLE_ID      AreaHoleIdentifier);

void myWritecs(PDEVDATA pdev,
               char    *chData,
               uint32_t dwSize,
               int16_t  indentlevel);

#endif //__COMMAND_HELPER_H__
