package com.mike.githubuploader;
import android.app.*;import android.os.*;import android.content.*;import android.net.Uri;import android.widget.*;import android.view.*;import android.provider.DocumentsContract;import org.json.*;import java.net.*;import java.io.*;import java.util.*;import java.util.zip.*;
public class MainActivity extends Activity {
 EditText token,repo; TextView status; Button repoPicker; Uri source; boolean folder; Button upload; String auth; ArrayList<String> names=new ArrayList<>();
 LinearLayout root, panel; TextView selected; android.content.SharedPreferences prefs; boolean dark; String destination; Uri picked; boolean pickedFolder;
 int dp(int n){return (int)(n*getResources().getDisplayMetrics().density);}
 public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("settings",0);dark=prefs.getBoolean("dark",true);setTheme(dark?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar);root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(16),dp(12),dp(16),dp(12));setContentView(root);TextView title=new TextView(this);title.setText("GitHub Uploader  /  3.1");title.setTextSize(24);root.addView(title);LinearLayout nav=new LinearLayout(this);root.addView(nav);for(String t:new String[]{"Upload","Builds","History","Settings"}){Button x=new Button(this);x.setText(t);x.setTextSize(11);nav.addView(x,new LinearLayout.LayoutParams(0,dp(48),1));x.setOnClickListener(v->page(t));}ScrollView scroll=new ScrollView(this);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));panel=new LinearLayout(this);panel.setOrientation(1);scroll.addView(panel);status=new TextView(this);status.setPadding(0,dp(8),0,0);root.addView(status);token=new EditText(this);token.setInputType(129);token.setHint("GitHub access token");repo=new EditText(this);repo.setSingleLine(true);repo.setHint("owner/repository");repo.setText(prefs.getString("repo",""));repoPicker=new Button(this);repoPicker.setAllCaps(false);repoPicker.setText("Choose repository  ▾");repoPicker.setOnClickListener(v->openRepoPicker());selected=new TextView(this);selected.setText("No project selected");try{token.setText(readToken());}catch(Exception e){msg("Enter token again");}page("Upload");if(token.length()>0)run(()->load());}
 void attach(View v){if(v.getParent()!=null)((android.view.ViewGroup)v.getParent()).removeView(v);panel.addView(v);}
 void heading(String t){TextView v=new TextView(this);v.setText(t);v.setTextSize(18);v.setPadding(0,dp(14),0,dp(5));panel.addView(v);}
 void page(String t){panel.removeAllViews();heading(t);if(t.equals("Upload")){attach(repoPicker);attach(repo);button(panel,"Refresh repositories",()->run(()->load()));button(panel,"Create repository",()->createRepoDialog());button(panel,"Select ZIP",()->pick(false));button(panel,"Select folder",()->pick(true));attach(selected);button(panel,"Preview and upload",()->{if(source==null){msg("Select a project first");return;}run(()->send());});}else if(t.equals("Settings")){attach(token);button(panel,"Connect / save securely",()->{try{saveToken(token.getText().toString());run(()->load());}catch(Exception e){msg(e.getMessage());}});button(panel,"Forget token",()->{if(busy){msg("Wait for the current operation to finish");return;}prefs.edit().remove("secret").apply();token.setText("");auth="";});button(panel,"Switch light / dark",()->{if(busy){msg("Wait for the current operation to finish");return;}prefs.edit().putBoolean("dark",!dark).apply();recreate();});}else if(t.equals("History")){heading(prefs.getString("history","No uploads yet"));}else{attach(repo);button(panel,"Refresh build status",()->run(()->builds()));button(panel,"Open Actions / APK downloads",()->{String r=repo.getText().toString();if(r.matches("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+"))startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/"+r+"/actions")));});} }
 Button button(LinearLayout l,String t,Runnable r){Button b=new Button(this);b.setText(t);b.setAllCaps(false);l.addView(b);b.setOnClickListener(v->r.run());return b;}
 javax.crypto.SecretKey key()throws Exception{java.security.KeyStore ks=java.security.KeyStore.getInstance("AndroidKeyStore");ks.load(null);if(!ks.containsAlias("uploader")){javax.crypto.KeyGenerator g=javax.crypto.KeyGenerator.getInstance("AES","AndroidKeyStore");g.init(new android.security.keystore.KeyGenParameterSpec.Builder("uploader",3).setBlockModes("GCM").setEncryptionPaddings("NoPadding").build());g.generateKey();}return (javax.crypto.SecretKey)ks.getKey("uploader",null);}
 void saveToken(String t)throws Exception{javax.crypto.Cipher c=javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");c.init(1,key());prefs.edit().putString("secret",android.util.Base64.encodeToString(c.getIV(),2)+":"+android.util.Base64.encodeToString(c.doFinal(t.getBytes("UTF-8")),2)).apply();}
 String readToken()throws Exception{String v=prefs.getString("secret","");if(v.isEmpty())return "";String[] a=v.split(":");javax.crypto.Cipher c=javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");c.init(2,key(),new javax.crypto.spec.GCMParameterSpec(128,android.util.Base64.decode(a[0],2)));return new String(c.doFinal(android.util.Base64.decode(a[1],2)),"UTF-8");}
 void builds()throws Exception{JSONArray a=new JSONObject(api("GET","/repos/"+destination+"/actions/runs?per_page=10",null)).getJSONArray("workflow_runs");StringBuilder b=new StringBuilder();for(int i=0;i<a.length();i++){JSONObject j=a.getJSONObject(i);b.append(j.optString("name")).append(" #").append(j.optInt("run_number")).append(" — ").append(j.optString("status")).append(" / ").append(j.optString("conclusion")).append("\n");}msg(b.length()==0?"No builds found":b.toString());}
 void msg(String t){runOnUiThread(()->status.setText(t));} interface Job{void go()throws Exception;} boolean busy=false;void run(Job j){if(busy){msg("Another operation is running");return;}auth=token.getText().toString().trim();if(auth.isEmpty()){msg("Connect your GitHub token in Settings first");return;}destination=repo.getText().toString().trim();picked=source;pickedFolder=folder;prefs.edit().putString("repo",destination).apply();busy=true;new Thread(()->{try{j.go();}catch(Exception e){msg("Error: "+e.getMessage());}finally{runOnUiThread(()->busy=false);}}).start();}
 void pick(boolean f){if(busy)return;Intent i=new Intent(f?Intent.ACTION_OPEN_DOCUMENT_TREE:Intent.ACTION_OPEN_DOCUMENT);if(!f){i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);}startActivityForResult(i,f?8:7);}protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if((r==7||r==8)&&c==RESULT_OK&&d!=null){folder=r==8;source=d.getData();selected.setText("Selected: "+source.getLastPathSegment());}}
 String api(String method,String path,JSONObject body)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL("https://api.github.com"+path).openConnection();c.setInstanceFollowRedirects(false);c.setRequestMethod(method);c.setRequestProperty("Authorization","Bearer "+auth);c.setRequestProperty("Accept","application/vnd.github+json");c.setRequestProperty("X-GitHub-Api-Version","2022-11-28");c.setConnectTimeout(20000);c.setReadTimeout(60000);if(body!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");try(OutputStream o=c.getOutputStream()){o.write(body.toString().getBytes("UTF-8"));}}int code=c.getResponseCode();String out;try(InputStream in=code<300?c.getInputStream():c.getErrorStream()){out=in==null?"":new String(read(in,10000000),"UTF-8");}finally{c.disconnect();}if(code>=300)throw new ApiError(code,out);return out;}
 byte[] read(InputStream in,int limit)throws Exception{if(in==null)throw new IOException("No response or file stream");ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(b.size()+n>limit)throw new IOException("File exceeds size limit");b.write(buf,0,n);}return b.toByteArray();}
 void load()throws Exception {load(false);}
 void load(boolean openWhenReady)throws Exception{
    msg("Loading GitHub repositories…");
    ArrayList<String> a=new ArrayList<>();
    for(int p=1;p<=20;p++){
      JSONArray j=new JSONArray(api("GET","/user/repos?per_page=100&sort=updated&page="+p,null));
      for(int i=0;i<j.length();i++){String full=j.getJSONObject(i).getString("full_name");if(!a.contains(full))a.add(full);}
      if(j.length()<100)break;
    }
    runOnUiThread(()->{
      names=a;
      repoPicker.setText("Choose repository  ▾  ("+a.size()+")");
      status.setText(a.size()+" repositories loaded");
      if(openWhenReady&&!isFinishing()&&!isDestroyed())showRepoPicker();
    });
 }
 void openRepoPicker(){
    if(!names.isEmpty()){showRepoPicker();return;}
    if(busy){msg("Loading repositories — tap Choose repository again when finished.");return;}
    if(token.getText().toString().trim().isEmpty()){msg("Open Settings and connect your GitHub token first.");return;}
    run(()->load(true));
 }
 void showRepoPicker(){
    LinearLayout fields=new LinearLayout(this);fields.setOrientation(1);fields.setPadding(dp(16),dp(8),dp(16),0);
    EditText search=new EditText(this);search.setSingleLine(true);search.setHint("Search repositories");fields.addView(search);
    TextView count=new TextView(this);count.setPadding(0,dp(5),0,dp(5));fields.addView(count);
    ListView list=new ListView(this);fields.addView(list,new LinearLayout.LayoutParams(-1,dp(300)));
    ArrayList<String> all=new ArrayList<>(names);Collections.sort(all,String.CASE_INSENSITIVE_ORDER);
    ArrayList<String> visible=new ArrayList<>(all);
    ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,visible);list.setAdapter(adapter);
    count.setText(all.size()+" repositories");
    AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Choose repository").setView(fields).setNegativeButton("Cancel",null).setNeutralButton("Refresh",(d,w)->run(()->load(true))).create();
    list.setOnItemClickListener((parent,view,position,id)->{
      String chosen=adapter.getItem(position);
      if(chosen==null)return;
      repo.setText(chosen);prefs.edit().putString("repo",chosen).apply();
      msg("Selected "+chosen);dialog.dismiss();
    });
    search.addTextChangedListener(new android.text.TextWatcher(){
      public void beforeTextChanged(CharSequence s,int start,int count,int after){}
      public void onTextChanged(CharSequence s,int start,int before,int length){
        String q=s.toString().trim().toLowerCase(Locale.ROOT);
        ArrayList<String> matches=new ArrayList<>();for(String name:all)if(name.toLowerCase(Locale.ROOT).contains(q))matches.add(name);
        adapter.clear();adapter.addAll(matches);adapter.notifyDataSetChanged();count.setText(matches.size()+" of "+all.size()+" repositories");
      }
      public void afterTextChanged(android.text.Editable s){}
    });
    dialog.show();
    if(dialog.getWindow()!=null)dialog.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
 }
 boolean skip(String p){return p.startsWith("__MACOSX/")||p.contains("/.git/")||p.startsWith(".git/")||p.endsWith(".DS_Store")||p.startsWith(".gradle/")||p.contains("/build/")||(p.equals("local.properties")||p.endsWith("/local.properties"))||p.endsWith(".jks")||p.endsWith(".keystore")||(p.endsWith(".env")||p.contains("/.env.")||p.startsWith(".env."));}
 void add(Map<String,byte[]> m,String p,byte[] b)throws Exception{if(p.startsWith("/")||(Arrays.asList(p.split("/",-1)).contains("..")||Arrays.asList(p.split("/",-1)).contains(".")||Arrays.asList(p.split("/",-1)).contains(""))||p.contains("\\"))throw new IOException("Unsafe path");if(!skip(p)){long size=b.length;for(byte[] x:m.values())size+=x.length;if(size>80000000||m.size()>=5000)throw new IOException("Project exceeds 80 MB or 5000 files");if(m.containsKey(p))throw new IOException("Duplicate project path: "+p);m.put(p,b);}}
 void walk(Uri tree,String id,String prefix,Map<String,byte[]> m)throws Exception{Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,id);try(android.database.Cursor c=getContentResolver().query(children,new String[]{"document_id","_display_name","mime_type"},null,null,null)){if(c==null)throw new IOException("Unable to read folder");while(c.moveToNext()){String p=prefix+c.getString(1),cid=c.getString(0);if(skip(p)||skip(p+"/"))continue;if(DocumentsContract.Document.MIME_TYPE_DIR.equals(c.getString(2)))walk(tree,cid,p+"/",m);else try(InputStream in=getContentResolver().openInputStream(DocumentsContract.buildDocumentUriUsingTree(tree,cid))){add(m,p,read(in,20000000));}}}}
 JSONObject obj(String k,Object v)throws Exception{return new JSONObject().put(k,v);}

 static class ApiError extends IOException {
    final int code;
    final String detail;
    ApiError(int code,String body){
      super("GitHub "+code+": "+message(body)+hint(code));this.code=code;this.detail=message(body);
    }
    static String message(String body){try{return new JSONObject(body).optString("message",body);}catch(Exception e){return body.length()>500?body.substring(0,500):body;}}
    static String hint(int code){switch(code){case 401:return " — Check token expiry in Settings.";case 403:return " — Check repository and token permissions.";case 404:return " — Check the repository name and token access.";case 409:return " — Repository or branch conflict; refresh and retry.";case 422:return " — Check branch rules, permissions and file paths.";default:return "";}}
    boolean empty(){return code==409&&detail.toLowerCase(Locale.ROOT).contains("empty");}
 }
 void createRepoDialog(){
    if(busy){msg("Another operation is running");return;}
    LinearLayout fields=new LinearLayout(this);fields.setPadding(dp(18),0,dp(18),0);fields.setOrientation(1);
    EditText name=new EditText(this);name.setHint("Repository name");name.setSingleLine(true);fields.addView(name);
    CheckBox privateRepo=new CheckBox(this);privateRepo.setText("Private repository");privateRepo.setChecked(true);fields.addView(privateRepo);
    new AlertDialog.Builder(this).setTitle("Create GitHub repository").setMessage("Creates a repository on your own GitHub account, with an initial README. Requires Administration: read/write on your token.").setView(fields).setNegativeButton("Cancel",null).setPositiveButton("Create",(d,w)->{
      String n=name.getText().toString().trim();boolean priv=privateRepo.isChecked();if(!n.matches("[A-Za-z0-9_.-]+")||n.equals(".")||n.equals("..")){msg("Enter a valid repository name");return;}
      run(()->{JSONObject created=new JSONObject(api("POST","/user/repos",obj("name",n).put("private",priv).put("auto_init",true)));String full=created.getString("full_name");destination=full;prefs.edit().putString("repo",full).apply();runOnUiThread(()->repo.setText(full));msg("Created "+full);load();runOnUiThread(()->repo.setText(full));msg("Created "+full+" — select your project to upload.");});
    }).show();
 }
 String ref(String base,String branch)throws Exception{
    return new JSONObject(api("GET",base+"/git/ref/heads/"+Uri.encode(branch),null)).getJSONObject("object").getString("sha");
 }
 boolean isEmpty(String base,ApiError e)throws Exception{
    if(e.empty())return true;
    if(e.code!=404&&e.code!=409)throw e;
    // A missing default branch is not necessarily an empty repository.
    try{return new JSONArray(api("GET",base+"/branches?per_page=1",null)).length()==0;}
    catch(ApiError second){if(second.empty())return true;throw e;}
 }
 String encodePath(String path){StringBuilder b=new StringBuilder();for(String segment:path.split("/")){if(b.length()>0)b.append('/');b.append(Uri.encode(segment));}return b.toString();}
 boolean confirmUpload(String r,String summary)throws Exception{
    java.util.concurrent.CountDownLatch latch=new java.util.concurrent.CountDownLatch(1);
    boolean[] yes={false};
    runOnUiThread(()->{if(isFinishing()||isDestroyed()){latch.countDown();return;}new AlertDialog.Builder(this).setTitle("Upload to "+r).setMessage(summary).setPositiveButton("Upload",(d,w)->{yes[0]=true;latch.countDown();}).setNegativeButton("Cancel",(d,w)->latch.countDown()).setOnCancelListener(d->latch.countDown()).show();});
    return latch.await(5,java.util.concurrent.TimeUnit.MINUTES)&&yes[0];
 }
 String blobHash(byte[] bytes)throws Exception{
    java.security.MessageDigest md=java.security.MessageDigest.getInstance("SHA-1");
    md.update(("blob "+bytes.length+"\0").getBytes("UTF-8"));
    StringBuilder hex=new StringBuilder();
    for(byte x:md.digest(bytes))hex.append(String.format(Locale.US,"%02x",x&255));
    return hex.toString();
 }
 void send()throws Exception{
    String r=destination;
    if(!r.matches("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+"))throw new IOException("Enter owner/repository");
    String base="/repos/"+r;
    Map<String,byte[]> raw=new LinkedHashMap<>();
    msg("Reading project…");
    if(pickedFolder)walk(picked,DocumentsContract.getTreeDocumentId(picked),"",raw);
    else try(ZipInputStream z=new ZipInputStream(getContentResolver().openInputStream(picked))){
      ZipEntry e;while((e=z.getNextEntry())!=null){if(!e.isDirectory()&&!skip(e.getName()))add(raw,e.getName(),read(z,20000000));z.closeEntry();}
    }
    if(raw.isEmpty())throw new IOException("No project files found");
    // Strip only a recognised ZIP wrapper, never a normal selected folder.
    String first=raw.keySet().iterator().next();
    String prefix=first.contains("/")?first.substring(0,first.indexOf('/')+1):"";
    boolean strip=!pickedFolder&&!prefix.isEmpty()&&!prefix.startsWith(".")&&!prefix.equals("app/")&&!prefix.equals("src/");
    for(String p:raw.keySet())if(!p.startsWith(prefix))strip=false;
    strip=strip&&(raw.containsKey(prefix+"settings.gradle")||raw.containsKey(prefix+"settings.gradle.kts")||raw.containsKey(prefix+"index.html")||raw.containsKey(prefix+"package.json"));
    Map<String,byte[]> files=new LinkedHashMap<>();
    for(Map.Entry<String,byte[]> e:raw.entrySet()){
      String path=strip?e.getKey().substring(prefix.length()):e.getKey();
      if(!skip(path))files.put(path,e.getValue());
    }
    if(files.isEmpty())throw new IOException("No eligible project files found");
    msg("Checking "+r+"…");
    String branch=new JSONObject(api("GET",base,null)).getString("default_branch");
    String head=null,tree=null;
    boolean empty=false;
    try{head=ref(base,branch);}catch(ApiError e){if(!isEmpty(base,e))throw new IOException("Default branch not available; no files changed.",e);empty=true;}
    Map<String,String> existing=new HashMap<>();
    if(!empty){
      tree=new JSONObject(api("GET",base+"/git/commits/"+head,null)).getJSONObject("tree").getString("sha");
      JSONObject remoteResult=new JSONObject(api("GET",base+"/git/trees/"+tree+"?recursive=1",null));
      if(remoteResult.optBoolean("truncated"))throw new IOException("Remote tree is too large to safely compare.");
      JSONArray remote=remoteResult.getJSONArray("tree");
      for(int i=0;i<remote.length();i++){JSONObject j=remote.getJSONObject(i);existing.put(j.getString("path"),j.getString("sha"));}
    }
    Map<String,byte[]> changed=new LinkedHashMap<>();
    int added=0,modified=0;
    for(Map.Entry<String,byte[]> e:files.entrySet()){
      if(!blobHash(e.getValue()).equals(existing.get(e.getKey()))){changed.put(e.getKey(),e.getValue());if(existing.containsKey(e.getKey()))modified++;else added++;}
    }
    if(changed.isEmpty()){msg("No changes to upload");return;}
    String summary=(empty?"Empty repository — will initialise it automatically.\n\n":"Branch: "+branch+"\n\n")+added+" new, "+modified+" modified, "+(files.size()-changed.size())+" unchanged. Other files retained.\n\nReview your project for secrets before continuing.";
    if(!confirmUpload(r,summary)){msg("Upload cancelled — no files changed.");return;}
    int total=changed.size(),n=0;
    if(empty){
      // GitHub's Contents API creates the first branch; don't use Git refs for this.
      // Prefer README so workflows are not triggered before the remaining files exist.
      String seed=changed.containsKey("README.md")?"README.md":null;
      if(seed==null)for(String path:changed.keySet())if(!path.startsWith(".github/workflows/")){seed=path;break;}
      if(seed==null)seed=changed.keySet().iterator().next();
      msg("Initialising empty repository…\n"+seed);
      // No SHA: GitHub will reject creation if this file already exists.
      JSONObject initial=new JSONObject(api("PUT",base+"/contents/"+encodePath(seed),obj("message","Initialise project from GitHub Uploader").put("content",android.util.Base64.encodeToString(changed.get(seed),2))));
      String initialCommit=initial.getJSONObject("commit").getString("sha");
      changed.remove(seed);n++;
      if(!changed.isEmpty()){
        // Read the actual default branch again; GitHub may take a moment to expose it.
        msg("Initial file committed. Waiting for the default branch…");
        for(int attempt=0;attempt<7;attempt++){
          try{
            branch=new JSONObject(api("GET",base,null)).getString("default_branch");
            head=ref(base,branch);
            break;
          }catch(ApiError e){if((e.code!=404&&e.code!=409)||attempt==6)throw new IOException("Initial file committed, but branch is not ready. Retry upload. "+e.getMessage());Thread.sleep(1000L*(attempt+1));}
        }
        if(!initialCommit.equals(head))throw new IOException("Repository changed after initialisation. Retry upload to merge with the latest branch.");
        tree=new JSONObject(api("GET",base+"/git/commits/"+head,null)).getJSONObject("tree").getString("sha");
      }
    }
    if(!changed.isEmpty()){
      JSONArray entries=new JSONArray();
      for(Map.Entry<String,byte[]> e:changed.entrySet()){
        String path=e.getKey();msg("Uploading file "+(++n)+" / "+total+"\n"+path);
        String sha=new JSONObject(api("POST",base+"/git/blobs",obj("content",android.util.Base64.encodeToString(e.getValue(),2)).put("encoding","base64"))).getString("sha");
        entries.put(obj("path",path).put("mode","100644").put("type","blob").put("sha",sha));
      }
      msg("Creating project commit…");
      String nt=new JSONObject(api("POST",base+"/git/trees",obj("base_tree",tree).put("tree",entries))).getString("sha");
      String commit=new JSONObject(api("POST",base+"/git/commits",obj("message","Upload project from Android").put("tree",nt).put("parents",new JSONArray().put(head)))).getString("sha");
      msg("Updating branch "+branch+"…");
      api("PATCH",base+"/git/refs/heads/"+Uri.encode(branch),obj("sha",commit).put("force",false));
    }
    prefs.edit().putString("history",new java.util.Date()+" — "+r+" — "+total+" files\n"+prefs.getString("history","")).apply();
    msg("Upload complete: "+total+" files. Open Builds to check GitHub Actions.");
 }
}
