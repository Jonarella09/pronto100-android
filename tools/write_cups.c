/* Test fixture writer; GPL-2.0-or-later. Uses the Mac's actual CUPS API. */
#include <cups/raster.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <fcntl.h>
#include <unistd.h>
int main(int argc,char **argv) {
    if(argc!=3)return 1;
    FILE *in=fopen(argv[1],"rb"); if(!in)return 2;
    char magic[8];uint32_t dims[2];if(fread(magic,1,8,in)!=8||memcmp(magic,"P100RGB1",8)||fread(dims,4,2,in)!=2)return 3;
    int fd=open(argv[2],O_WRONLY|O_CREAT|O_TRUNC,0600);if(fd<0)return 4;
    cups_raster_t *r=cupsRasterOpen(fd,CUPS_RASTER_WRITE);
    cups_page_header2_t h={0};h.NumCopies=1;h.HWResolution[0]=h.HWResolution[1]=300;
    h.cupsWidth=dims[0];h.cupsHeight=dims[1];h.cupsBitsPerColor=8;h.cupsBitsPerPixel=24;h.cupsBytesPerLine=dims[0]*3;h.cupsColorSpace=CUPS_CSPACE_RGB;h.cupsNumColors=3;
    h.PageSize[0]=153;h.PageSize[1]=243;h.cupsPageSize[0]=153;h.cupsPageSize[1]=243;
    if(!cupsRasterWriteHeader2(r,&h))return 5;
    unsigned char *row=malloc(h.cupsBytesPerLine);
    for(unsigned y=0;y<h.cupsHeight;y++){if(fread(row,1,h.cupsBytesPerLine,in)!=h.cupsBytesPerLine)return 6;if(cupsRasterWritePixels(r,row,h.cupsBytesPerLine)!=h.cupsBytesPerLine)return 7;}
    free(row);fclose(in);cupsRasterClose(r);close(fd);return 0;
}
