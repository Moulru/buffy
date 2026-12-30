#include "llama.h"
#include <atomic>
#include <string>
#include <vector>
#include <mutex>
#include <iostream>
static std::mutex lock;
static llama_model *model=nullptr;
static std::atomic<int> cancelId{0};
static bool aborted(void* n){return cancelId.load()!=*static_cast<int*>(n);}
static bool ensureModel(const char* path){
 if(!model){
  static std::once_flag init;
  std::call_once(init,[]{llama_backend_init();});
  auto mp=llama_model_default_params();
  mp.n_gpu_layers=0;
  model=llama_model_load_from_file(path,mp);

 }
 return model!=nullptr;
}
static std::string generate(const std::string& path,const std::string& prompt,int limit,int threads){
 int ticket=cancelId.load();
 std::lock_guard<std::mutex> guard(lock);
 if(aborted(&ticket))return "";
 if(!ensureModel(path.c_str()))return "";
 auto vocab=llama_model_get_vocab(model);
 std::vector<llama_token> tok(1500);
 int n=llama_tokenize(vocab,prompt.data(),prompt.size(),tok.data(),tok.size(),true,true);
 if(n<1||aborted(&ticket))return "";
 auto cp=llama_context_default_params();
 cp.n_ctx=1664;cp.n_batch=512;cp.n_ubatch=128;
 cp.n_threads=cp.n_threads_batch=threads;
 cp.abort_callback=aborted;cp.abort_callback_data=&ticket;
 auto ctx=llama_init_from_model(model,cp);
 if(!ctx)return "";
 auto sm=llama_sampler_chain_init(llama_sampler_chain_default_params());
 bool genre=prompt.find("What is the most specific video game genre?")!=std::string::npos;
 if(genre||prompt.find("Game intent router.")!=std::string::npos){
  const char *grammar=genre?R"GBNF(root ::= " "? ("RPG" | "Survival" | "Strategy" | "Shooter" | "Cards" | "Action" | "General") "\n"?
)GBNF":R"GBNF(root ::= " "? ("0" | view) "\n"?
view ::= "게임 시작" | "화제" | "위치" | "보상" | "제작" | "세팅" | "전투" | "비교" | "공략" | "잡담"
text ::= [가-힣A-Za-z0-9] [가-힣A-Za-z0-9 :'-]{0,43}
)GBNF";
  auto guard=llama_sampler_init_grammar(vocab,grammar,"root");
  if(guard)llama_sampler_chain_add(sm,guard);
 }
 llama_sampler_chain_add(sm,llama_sampler_init_greedy());
 std::string out;
 int i=0;
 while(i<n&&!aborted(&ticket)){
  int len=std::min(512,n-i);
  if(llama_decode(ctx,llama_batch_get_one(tok.data()+i,len)))break;
  i+=len;
 }
 for(int j=0;i==n&&j<limit&&!aborted(&ticket);j++){
  auto id=llama_sampler_sample(sm,ctx,-1);
  if(llama_vocab_is_eog(vocab,id))break;
  char buf[512];int size=llama_token_to_piece(vocab,id,buf,sizeof(buf),0,true);
  if(size<0)break;
  out.append(buf,size);
  if(out.find('\n')!=std::string::npos||llama_decode(ctx,llama_batch_get_one(&id,1)))break;
 }
 llama_sampler_free(sm);llama_free(ctx);
 return aborted(&ticket)?"":out;
}
#if defined(__ANDROID__) || defined(BUFFY_JNI)
#include <jni.h>
// Rank-4 output residual. Only the bundled, signed head is accepted.
#include <cmath>
#include <memory>
#include <algorithm>
struct Head {
 int32_t tokens[672];
 float a[2048][4], b[672][4];
};
static double likelihood(llama_context *ctx,const Head &head,const std::string &line,bool closed){
 auto vocab=llama_model_get_vocab(model);
 llama_memory_clear(llama_get_memory(ctx),true);
 llama_token ids[64];
 int n=llama_tokenize(vocab,line.data(),line.size(),ids,64,true,false);
 if(n<4||ids[2]!=25)return NAN;
 auto batch=llama_batch_get_one(ids,n);
 std::vector<int8_t> all(n,1);
 batch.logits=all.data();
 if(llama_decode(ctx,batch))return NAN;
 double base=0,delta=0;
 for(int i=2;i<n-1;i++){
  auto h=llama_get_embeddings_ith(ctx,i);
  auto z=llama_get_logits_ith(ctx,i);
  if(!h||!z)return NAN;
  const auto id=ids[i+1];
  const int size=llama_vocab_n_tokens(vocab);
  float peak=*std::max_element(z,z+size);
  double sum=0;
  for(int k=0;k<size;k++)sum+=std::exp(z[k]-peak);
  base+=z[id]-peak-std::log(sum);
  auto pos=std::lower_bound(head.tokens,head.tokens+672,id)-head.tokens;
  if(pos==672||head.tokens[pos]!=id)continue;
  double norm=0,projection[4]={};
  for(int j=0;j<2048;j++){
   norm+=double(h[j])*h[j];
   for(int k=0;k<4;k++)projection[k]+=h[j]*head.a[j][k];
  }
  for(int k=0;k<4;k++)delta+=projection[k]*head.b[pos][k]/std::max(1e-8,std::sqrt(norm));
 }
 return (base+std::max(-.3,std::min(.3,delta/(n-3))))/(closed?std::sqrt(n-3):1);
}
extern "C" JNIEXPORT jdouble JNICALL Java_app_sidekick_guide_BuffyModel_evaluate(
 JNIEnv* e,jclass,jstring path,jbyteArray weights,jbyteArray input,jboolean closed){
 try{
  int ticket=cancelId.load();
  std::unique_lock<std::mutex> guard(lock,std::try_to_lock);
  if(!guard||e->GetArrayLength(weights)!=sizeof(Head))return NAN;
  if(!model){
   const char* p=e->GetStringUTFChars(path,nullptr);
   if(!p)return NAN;
   auto loaded=ensureModel(p);
   e->ReleaseStringUTFChars(path,p);
   if(!loaded)return NAN;
  }
  if(aborted(&ticket)||llama_model_n_embd(model)!=2048)return NAN;
  std::unique_ptr<Head> head(new Head);
  e->GetByteArrayRegion(weights,0,sizeof(Head),reinterpret_cast<jbyte*>(head.get()));
  auto cp=llama_context_default_params();
  cp.n_ctx=cp.n_batch=cp.n_ubatch=128;
  cp.n_threads=cp.n_threads_batch=3;
  cp.embeddings=true;
  cp.pooling_type=LLAMA_POOLING_TYPE_NONE;
  cp.abort_callback=aborted;cp.abort_callback_data=&ticket;
  std::unique_ptr<llama_context,decltype(&llama_free)> ctx(llama_init_from_model(model,cp),llama_free);
  if(!ctx)return NAN;
  if(aborted(&ticket))return NAN;
  std::string line(e->GetArrayLength(input),0);
  e->GetByteArrayRegion(input,0,line.size(),reinterpret_cast<jbyte*>(&line[0]));
  double value=likelihood(ctx.get(),*head,line,closed);
  return aborted(&ticket)?NAN:value;
 }catch(...){return NAN;}
}

extern "C" JNIEXPORT jbyteArray JNICALL Java_app_sidekick_guide_Brain_infer(JNIEnv* env,jclass,jstring path,jbyteArray input,jint limit,jint threads){
 const char* p=env->GetStringUTFChars(path,nullptr);
 std::string file(p);env->ReleaseStringUTFChars(path,p);
 std::string prompt(env->GetArrayLength(input),0);
 env->GetByteArrayRegion(input,0,prompt.size(),reinterpret_cast<jbyte*>(&prompt[0]));
 std::string r;
 try{r=generate(file,prompt,limit,threads);}catch(...){return nullptr;}
 auto a=env->NewByteArray(r.size());
 if(a)env->SetByteArrayRegion(a,0,r.size(),reinterpret_cast<const jbyte*>(r.data()));
 return a;
}
extern "C" JNIEXPORT void JNICALL Java_app_sidekick_guide_Brain_cancel(JNIEnv*,jclass){cancelId++;}
extern "C" JNIEXPORT void JNICALL Java_app_sidekick_guide_Brain_release(JNIEnv*,jclass){
 std::lock_guard<std::mutex> guard(lock);
 if(model){llama_model_free(model);model=nullptr;}
}
#else
int main(int argc,char** argv){
 std::string line;
 while(std::getline(std::cin,line)){
  for(size_t i;(i=line.find("\\n"))!=std::string::npos;)line.replace(i,2,"\n");
  int lim=std::stoi(line);line.erase(0,line.find(" ")+1);auto ans=generate(argv[1],line,lim,3);std::cout<<ans.substr(0,ans.find("\n"))<<std::endl;
 }
}
#endif
