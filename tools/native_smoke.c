/* Runs the same native encoder directly on a connected Android test device. */
#include <stdio.h>
int pronto_encode(const char *,const char *,const char *,const char *);
int main(int argc,char **argv) {
    if(argc!=5){fputs("Usage: native-smoke ppd input.rgb output.prn options\n",stderr);return 2;}
    return pronto_encode(argv[1],argv[2],argv[3],argv[4]);
}
