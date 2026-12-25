package br.com.rpm.imoveispro;
import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Intent;
import android.content.ContentResolver;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.util.Base64;
import androidx.activity.result.ActivityResult;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.ActivityCallback;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.OutputStream;
@CapacitorPlugin(name="RpmPhotos")
public class RpmPhotos extends Plugin {
    private SharedPreferences prefs(){return getContext().getSharedPreferences("rpm_photo_root",0);}
    @PluginMethod public void chooseRoot(PluginCall call){
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION|Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
        try{startActivityForResult(call,intent,"rootResult");}catch(Exception e){call.reject("Seletor de pastas indisponível.");}
    }
    @ActivityCallback private void rootResult(PluginCall call, ActivityResult result){
        if(call==null)return;
        if(result.getResultCode()!=Activity.RESULT_OK||result.getData()==null||result.getData().getData()==null){call.reject("Seleção cancelada","CANCELLED");return;}
        Uri tree=result.getData().getData();
        try{
            int flags=result.getData().getFlags()&(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            getContext().getContentResolver().takePersistableUriPermission(tree,flags);
            if((flags&Intent.FLAG_GRANT_WRITE_URI_PERMISSION)==0)throw new IllegalStateException("Pasta sem permissão de escrita.");
            prefs().edit().putString("root",tree.toString()).apply();
            JSObject out=new JSObject();out.put("folder",DocumentsContract.getTreeDocumentId(tree));out.put("ready",true);call.resolve(out);
        }catch(Exception e){call.reject("Não foi possível autorizar a pasta: "+e.getMessage());}
    }
    @PluginMethod public void rootStatus(PluginCall call){
        String root=prefs().getString("root","");
        boolean ready=false;for(android.content.UriPermission p:getContext().getContentResolver().getPersistedUriPermissions()){if(p.getUri().toString().equals(root)&&p.isWritePermission())ready=true;}
        JSObject out=new JSObject();out.put("ready",ready);out.put("folder",ready?DocumentsContract.getTreeDocumentId(Uri.parse(root)):"");call.resolve(out);
    }
    private Uri findFolder(Uri tree,Uri parent,String name)throws Exception{
        ContentResolver cr=getContext().getContentResolver();
        Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,DocumentsContract.getDocumentId(parent));
        try(Cursor c=cr.query(children,new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE},null,null,null)){
            if(c==null)throw new IllegalStateException("Não foi possível consultar a pasta.");
            while(c.moveToNext()){if(name.equals(c.getString(1))&&DocumentsContract.Document.MIME_TYPE_DIR.equals(c.getString(2)))return DocumentsContract.buildDocumentUriUsingTree(tree,c.getString(0));}
        }
        Uri folder=DocumentsContract.createDocument(cr,parent,DocumentsContract.Document.MIME_TYPE_DIR,name);
        if(folder==null)throw new IllegalStateException("Não foi possível criar a subpasta.");
        return folder;
    }
    @PluginMethod public void savePropertyPhotos(PluginCall call){
        String id=call.getString("propertyId",""),root=prefs().getString("root","");JSArray photos=call.getArray("photos");
        if(!id.matches("[A-Za-z0-9-]{1,100}")||photos==null||photos.length()>30||root.isEmpty()){call.reject("Configure a pasta e verifique o imóvel.");return;}
        new Thread(()->{
            int written=0;
            try{
                Uri tree=Uri.parse(root),parent=DocumentsContract.buildDocumentUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree));
                Uri folder=findFolder(tree,parent,"IMOVEL-"+id);
                Uri batch=findFolder(tree,folder,"Fotos-"+System.currentTimeMillis()+"-"+java.util.UUID.randomUUID().toString().substring(0,8));
                for(int i=0;i<photos.length();i++){
                    String s=photos.getString(i);
                    if(!s.matches("^data:image/(jpeg|png|webp);base64,[A-Za-z0-9+/=]+$"))throw new IllegalArgumentException("Formato de foto inválido.");
                    String type=s.substring(5,s.indexOf(';')),ext=type.equals("image/jpeg")?"jpg":type.substring(6);
                    byte[] bytes=Base64.decode(s.substring(s.indexOf(',')+1),Base64.DEFAULT);
                    Uri dest=DocumentsContract.createDocument(getContext().getContentResolver(),batch,type,String.format(java.util.Locale.ROOT,"foto-%02d.%s",i+1,ext));
                    if(dest==null)throw new IllegalStateException("Pasta não permite criar arquivos.");
                    try(OutputStream os=getContext().getContentResolver().openOutputStream(dest)){if(os==null)throw new IllegalStateException("Não foi possível abrir o arquivo.");os.write(bytes);}
                    written++;
                }
                JSObject out=new JSObject();out.put("written",written);out.put("folder",DocumentsContract.getDocumentId(folder));out.put("batch",DocumentsContract.getDocumentId(batch));call.resolve(out);
            }catch(Exception e){call.reject("Gravação incompleta ("+written+" fotos). Verifique a pasta: "+e.getMessage());}
        }).start();
    }
    @PluginMethod public void authenticateDevice(PluginCall call) {
        try {
            KeyguardManager keyguard=(KeyguardManager)getContext().getSystemService(android.content.Context.KEYGUARD_SERVICE);
            if(keyguard==null||!keyguard.isDeviceSecure()){call.reject("Configure o PIN, padrão ou senha de bloqueio do Android primeiro.");return;}
            Intent intent=keyguard.createConfirmDeviceCredentialIntent("RPM Imóveis PRO","Confirme a proteção de tela do aparelho");
            if(intent==null){call.reject("A autenticação do aparelho está indisponível.");return;}
            startActivityForResult(call,intent,"authResult");
        }catch(Exception e){call.reject("Não foi possível solicitar a autenticação do aparelho.");}
    }
    @ActivityCallback private void authResult(PluginCall call, ActivityResult result){
        if(call==null)return;
        if(result.getResultCode()==Activity.RESULT_OK)call.resolve();
        else call.reject("Autenticação cancelada.","CANCELLED");
    }
    @PluginMethod public void writeManagedFile(PluginCall call){
        String id=call.getString("propertyId",""),category=call.getString("category",""),name=call.getString("name",""),mime=call.getString("mime",""),data=call.getString("base64",""),root=prefs().getString("root","");
        boolean backup=category.equals("Backups");
        if(root.isEmpty()||(!backup&&!category.equals("Documentos")&&!category.equals("Propostas"))||(!backup&&!id.matches("[A-Za-z0-9-]{1,100}"))||!name.matches("[A-Za-z0-9._-]{1,150}")||name.equals(".")||name.equals("..")||!(backup?mime.equals("application/json"):mime.equals("application/pdf")||mime.equals("image/jpeg")||mime.equals("image/png")||mime.equals("image/webp"))||data.length()>(backup?50*1024*1024:15*1024*1024)){call.reject("Arquivo ou destino inválido.");return;}
        new Thread(()->{
            try {
                byte[] bytes=Base64.decode(data,Base64.DEFAULT);
                if(bytes.length>(backup?35*1024*1024:10*1024*1024))throw new IllegalArgumentException("Arquivo acima do limite.");
                Uri tree=Uri.parse(root),parent=DocumentsContract.buildDocumentUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree));
                if(!backup)parent=findFolder(tree,parent,"IMOVEL-"+id);
                Uri folder=findFolder(tree,parent,category);
                Uri dest=DocumentsContract.createDocument(getContext().getContentResolver(),folder,mime,name);
                if(dest==null)throw new IllegalStateException("Destino não permite gravar arquivos.");
                try(OutputStream stream=getContext().getContentResolver().openOutputStream(dest)){if(stream==null)throw new IllegalStateException("Não foi possível abrir o arquivo.");stream.write(bytes);}
                JSObject out=new JSObject();out.put("folder",DocumentsContract.getDocumentId(folder));out.put("name",name);call.resolve(out);
            }catch(Exception e){call.reject("Falha na gravação: "+e.getMessage());}
        }).start();
    }
    @PluginMethod public void openExternal(PluginCall call){
        String raw=call.getString("url","");
        try{
            android.net.Uri uri=android.net.Uri.parse(raw);
            String scheme=uri.getScheme();
            Intent intent;
            if("https".equalsIgnoreCase(scheme)&&uri.getHost()!=null&&uri.getUserInfo()==null){
                intent=new Intent(Intent.ACTION_VIEW,uri);
            }else if("tel".equalsIgnoreCase(scheme)&&raw.matches("tel:\\+?[0-9]{10,15}")){
                intent=new Intent(Intent.ACTION_DIAL,uri);
            }else{
                call.reject("Link externo inválido.");return;
            }
            getActivity().runOnUiThread(()->{
                try{getActivity().startActivity(intent);call.resolve();}
                catch(Exception e){call.reject("Nenhum aplicativo disponível para abrir o link.");}
            });
        }catch(Exception e){call.reject("Não foi possível abrir o endereço.");}
    }
}
