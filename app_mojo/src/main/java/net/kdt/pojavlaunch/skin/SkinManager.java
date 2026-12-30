package net.kdt.pojavlaunch.skin;
import java.io.*;import java.net.*;import java.nio.charset.StandardCharsets;import java.nio.file.*;import java.util.UUID;
public class SkinManager{
public enum Type{MICROSOFT,ELYBY,OFFLINE}
public static void uploadSkin(Type t,String tok,String uuid,File png,boolean slim)throws IOException{
if(t==Type.MICROSOFT)multipart("POST","https://api.minecraftservices.com/minecraft/profile/skins",tok,slim?"slim":"classic",png);
else if(t==Type.ELYBY)multipart("PUT","https://authserver.ely.by/api/user/profile/"+uuid.replace("-","")+"/skin",tok,slim?"slim":"default",png);
else{save(uuid,"skin.png",png);saveText(uuid,"model.txt",slim?"slim":"classic");}}
public static void setMicrosoftCape(String tok,String id)throws IOException{
if(id==null)request("DELETE","https://api.minecraftservices.com/minecraft/profile/capes/active",tok,null);
else request("PUT","https://api.minecraftservices.com/minecraft/profile/capes/active",tok,"{\"capeId\":\""+id+"\"}");}
public static void uploadCape(Type t,String tok,String uuid,File png)throws IOException{
if(t==Type.ELYBY)multipart("PUT","https://authserver.ely.by/api/user/profile/"+uuid.replace("-","")+"/cape",tok,null,png);
else if(t==Type.OFFLINE)save(uuid,"cape.png",png);}
public static void removeCape(Type t,String tok,String uuid)throws IOException{
if(t==Type.MICROSOFT)setMicrosoftCape(tok,null);
else if(t==Type.ELYBY)request("DELETE","https://authserver.ely.by/api/user/profile/"+uuid.replace("-","")+"/cape",tok,null);
else Files.deleteIfExists(dir(uuid).resolve("cape.png"));}
public static Path dir(String u){return Paths.get("/sdcard/Android/data/git.artdeell.mjlaunch/files/skins",u);}
static void save(String u,String n,File s)throws IOException{Files.createDirectories(dir(u));Files.copy(s.toPath(),dir(u).resolve(n),StandardCopyOption.REPLACE_EXISTING);}
static void saveText(String u,String n,String x)throws IOException{Files.createDirectories(dir(u));Files.write(dir(u).resolve(n),x.getBytes(StandardCharsets.UTF_8));}
static void multipart(String m,String url,String tok,String model,File png)throws IOException{
String b="----Mojo"+System.currentTimeMillis();HttpURLConnection c=open(m,url,tok);
c.setRequestProperty("Content-Type","multipart/form-data; boundary="+b);
try(OutputStream o=c.getOutputStream()){
if(model!=null){o.write(("--"+b+"\r\nContent-Disposition: form-data; name=\"variant\"\r\n\r\n"+model+"\r\n").getBytes(StandardCharsets.UTF_8));}
o.write(("--"+b+"\r\nContent-Disposition: form-data; name=\"file\"; filename=\"skin.png\"\r\nContent-Type: image/png\r\n\r\n").getBytes(StandardCharsets.UTF_8));
Files.copy(png.toPath(),o);
o.write(("\r\n--"+b+"--\r\n").getBytes(StandardCharsets.UTF_8));
}
check(c);
}
static HttpURLConnection open(String m,String url,String tok)throws IOException{
HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
c.setRequestMethod(m);c.setDoOutput(true);
c.setRequestProperty("Authorization","Bearer "+tok);
return c;
}
static void request(String m,String url,String tok,String body)throws IOException{
HttpURLConnection c=open(m,url,tok);
if(body!=null){c.setRequestProperty("Content-Type","application/json");
try(OutputStream o=c.getOutputStream()){o.write(body.getBytes(StandardCharsets.UTF_8));}}
else c.setDoOutput(false);
check(c);
}
static void check(HttpURLConnection c)throws IOException{
int code=c.getResponseCode();
if(code<200||code>=300)throw new IOException("HTTP "+code);
}
}
