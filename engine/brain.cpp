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
static std::string generate(const std::string& path,const std::string& prompt,int limit,int threads){
 int ticket=cancelId.load();
 std::lock_guard<std::mutex> guard(lock);
 if(aborted(&ticket))return "";
 if(!model){
  static std::once_flag init;
  std::call_once(init,[]{llama_backend_init();});
  auto mp=llama_model_default_params();
  mp.n_gpu_layers=0;
  model=llama_model_load_from_file(path.c_str(),mp);
  if(!model)return "";
 }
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
#ifdef __ANDROID__
#include <jni.h>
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
