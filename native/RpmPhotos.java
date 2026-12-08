package br.com.rpm.imoveispro;
import android.app.Activity;
import android.content.Intent;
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
    @PluginMethod public void export(PluginCall call) {
        JSArray photos=call.getArray("photos");
        if(photos==null || photos.length()==0 || photos.length()>30){call.reject("Selecione de 1 a 30 fotos.");return;}
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION|Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
        try{startActivityForResult(call,intent,"folderResult");}catch(Exception e){call.reject("Seletor de pastas indisponível.");}
    }
    @ActivityCallback private void folderResult(PluginCall call, ActivityResult result) {
        if(call==null)return;
        if(result.getResultCode()!=Activity.RESULT_OK || result.getData()==null || result.getData().getData()==null){call.reject("Seleção cancelada","CANCELLED");return;}
        Uri tree=result.getData().getData();
        new Thread(()->{
            int written=0;
            try{
                Uri parent=DocumentsContract.buildDocumentUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree));
                JSArray photos=call.getArray("photos");
                String stamp=Long.toString(System.currentTimeMillis());
                for(int i=0;i<photos.length();i++){
                    String s=photos.getString(i);
                    if(!s.startsWith("data:image/jpeg;base64,"))throw new IllegalArgumentException("Formato de foto inválido.");
                    byte[] bytes=Base64.decode(s.substring(s.indexOf(',')+1),Base64.DEFAULT);
                    Uri dest=DocumentsContract.createDocument(getContext().getContentResolver(),parent,"image/jpeg","RPM-"+stamp+"-"+(i+1)+".jpg");
                    if(dest==null)throw new IllegalStateException("Pasta não permite criar arquivos.");
                    try(OutputStream os=getContext().getContentResolver().openOutputStream(dest)){if(os==null)throw new IllegalStateException("Não foi possível abrir o arquivo.");os.write(bytes);}
                    written++;
                }
                JSObject out=new JSObject();out.put("written",written);out.put("folder",tree.toString());call.resolve(out);
            }catch(Exception e){call.reject("Exportadas "+written+" foto(s). Falha: "+e.getMessage());}
        }).start();
    }
}
