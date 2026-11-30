/* SPDX-License-Identifier: GPL-2.0-or-later */
/* Android adapter for the Magicard GPL driver. GPL-2.0-or-later. */
#include "shim/cups/ppd.h"
#include "shim/cups/raster.h"
#include <stdarg.h>
#include <pthread.h>
#include <errno.h>

FILE *pronto_output;
static const char *pronto_ppd;
static pthread_mutex_t lock = PTHREAD_MUTEX_INITIALIZER;
int magicard_filter_main(int,char **);
int pronto_printf(const char *fmt, ...) {
    va_list ap; va_start(ap,fmt); int n=vfprintf(pronto_output,fmt,ap); va_end(ap); return n;
}
int pronto_putchar(int c) { return fputc(c,pronto_output); }
ppd_option_t *ppdFindOption(ppd_file_t *p,const char *k) {
    for(int i=0;i<p->count;i++) if(!strcmp(p->options[i].keyword,k)) return &p->options[i];
    return NULL;
}
ppd_file_t *ppdOpenFile(const char *unused) {
    (void)unused; FILE *f=fopen(pronto_ppd,"r"); if(!f) return NULL;
    ppd_file_t *p=calloc(1,sizeof(*p)); if(!p) {fclose(f); return NULL;}
    char line[4096];
    /* Only default selections from this bundled, trusted Pronto100 PPD. */
    while(fgets(line,sizeof line,f)) {
        if(!strncmp(line,"*cupsModelNumber:",17)) p->model_number=atoi(line+17);
        if(!strncmp(line,"*Default",8) && p->count<128) {
            char *colon=strchr(line+8,':'); if(!colon) continue; *colon=0;
            ppd_option_t *o=&p->options[p->count++]; snprintf(o->keyword,sizeof o->keyword,"%s",line+8);
            char *v=colon+1; while(*v==' ' || *v=='\t' || *v=='\"') v++;
            v[strcspn(v,"\"\r\n \t")]=0;
            snprintf(o->defchoice,sizeof o->defchoice,"%s",v);
            snprintf(o->selected.choice,sizeof o->selected.choice,"%s",v);
        }
    }
    rewind(f);
    while(fgets(line,sizeof line,f)) {
        for(int i=0;i<p->count;i++) {
            ppd_option_t *o=&p->options[i]; char prefix[300];
            snprintf(prefix,sizeof prefix,"*%s %s",o->keyword,o->defchoice);
            size_t n=strlen(prefix); if(strncmp(line,prefix,n)) continue;
            char *slash=line[n]=='/'?line+n+1:NULL; char *colon=strchr(line+n,':');
            if(!colon) continue;
            if(slash && slash<colon) { *colon=0; snprintf(o->selected.text,sizeof o->selected.text,"%s",slash); *colon=':'; }
            snprintf(o->selected.code,sizeof o->selected.code,"%s",colon+1);
        }
    }
    fclose(f); if(p->model_number!=131) {free(p); return NULL;} return p;
}
void ppdClose(ppd_file_t *p) { free(p); }
void ppdMarkDefaults(ppd_file_t *p) {(void)p;}
ppd_choice_t *ppdFindChoice(ppd_option_t *o,const char *v) {return o && !strcmp(o->selected.choice,v)?&o->selected:NULL;}
ppd_choice_t *ppdFindMarkedChoice(ppd_file_t *p,const char *k) {ppd_option_t *o=ppdFindOption(p,k);return o?&o->selected:NULL;}
int cupsParseOptions(const char *s,int n,cups_option_t **out) {
    (void)n; *out=NULL; char *copy=strdup(s),*save=NULL; int count=0;
    for(char *t=strtok_r(copy," ",&save);t;t=strtok_r(NULL," ",&save)) {
        char *eq=strchr(t,'='); if(!eq) continue; *eq++=0;
        cups_option_t *newp=realloc(*out,(count+1)*sizeof(**out));
        if(!newp) break; *out=newp;
        (*out)[count].name=strdup(t); (*out)[count++].value=strdup(eq);
    }
    free(copy); return count;
}
int cupsMarkOptions(ppd_file_t *p,int n,cups_option_t *a) {
    for(int i=0;i<n;i++) {ppd_option_t *o=ppdFindOption(p,a[i].name); if(o) snprintf(o->selected.choice,sizeof o->selected.choice,"%s",a[i].value);}
    return 0;
}
void cupsFreeOptions(int n,cups_option_t *a) {for(int i=0;i<n;i++){free(a[i].name);free(a[i].value);}free(a);}
cups_raster_t *cupsRasterOpen(int fd,cups_mode_t mode) {
    (void)mode; cups_raster_t *r=calloc(1,sizeof(*r)); if(!r) return NULL;
    r->file=fdopen(dup(fd),"rb"); if(!r->file){free(r);return NULL;} return r;
}
unsigned cupsRasterReadHeader2(cups_raster_t *r,cups_page_header2_t *h) {
    if(!r || r->header_read++) return 0;
    char magic[8]; unsigned char dims[8];
    if(fread(magic,1,8,r->file)!=8 || memcmp(magic,"P100RGB1",8) || fread(dims,1,8,r->file)!=8) return 0;
    uint32_t w=0,height=0; for(int i=0;i<4;i++){w|=(uint32_t)dims[i]<<(8*i);height|=(uint32_t)dims[i+4]<<(8*i);}
    if(w!=642 || height!=1013) return 0;
    memset(h,0,sizeof(*h)); h->NumCopies=1; h->cupsHeight=height; h->cupsBytesPerLine=w*3; return 1;
}
unsigned cupsRasterReadPixels(cups_raster_t *r,unsigned char *p,unsigned n) {return (unsigned)fread(p,1,n,r->file);}
void cupsRasterClose(cups_raster_t *r) {if(r){fclose(r->file);free(r);}}
ssize_t cupsBackChannelRead(char *p,size_t n,double timeout) {(void)p;(void)n;(void)timeout;return 0;}

int pronto_encode(const char *ppd,const char *input,const char *output,const char *options) {
    pthread_mutex_lock(&lock);
    pronto_ppd=ppd; pronto_output=fopen(output,"wb");
    if(!pronto_output){pthread_mutex_unlock(&lock);return -1;}
    char *args[]={"rastertoultra","1","android","Pronto100 card","1",(char*)options,(char*)input,NULL};
    int result=magicard_filter_main(7,args);
    if(ferror(pronto_output)) result=-2;
    if(fclose(pronto_output)) result=-3;
    pronto_output=NULL; pronto_ppd=NULL;
    pthread_mutex_unlock(&lock); return result;
}
#ifdef __ANDROID__
#include <jni.h>
JNIEXPORT jint JNICALL Java_dev_pronto_android_NativeDriver_encode(JNIEnv *e,jclass c,jstring ppd,jstring input,jstring output,jstring options) {
    (void)c;
    const char *p=(*e)->GetStringUTFChars(e,ppd,0), *i=(*e)->GetStringUTFChars(e,input,0), *o=(*e)->GetStringUTFChars(e,output,0), *s=(*e)->GetStringUTFChars(e,options,0);
    int rc=pronto_encode(p,i,o,s);
    (*e)->ReleaseStringUTFChars(e,ppd,p);(*e)->ReleaseStringUTFChars(e,input,i);(*e)->ReleaseStringUTFChars(e,output,o);(*e)->ReleaseStringUTFChars(e,options,s);return rc;
}
#endif
