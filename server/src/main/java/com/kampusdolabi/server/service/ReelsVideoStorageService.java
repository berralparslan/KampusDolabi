package com.kampusdolabi.server.service;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpStatus;
import java.nio.file.*;
import java.io.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;
import static com.kampusdolabi.server.service.CuzdanService.hata;
@Service
public class ReelsVideoStorageService {
    private final Path root=Path.of("uploads","reels").toAbsolutePath().normalize();
    public record Video(String ad,long boyut,BigDecimal sure){}
    private Path yol(String ad){if(ad==null||!ad.matches("[0-9a-f-]{36}\\.mp4"))throw hata(HttpStatus.NOT_FOUND,"Video bulunamadi.");return root.resolve(ad);}
    public Video kaydet(MultipartFile f){
        if(f==null||f.isEmpty()||f.getSize()>100_000_000)throw hata(HttpStatus.BAD_REQUEST,"MP4 en fazla 100 MB olabilir.");
        String ad=UUID.randomUUID()+".mp4";Path p=yol(ad);
        try{Files.createDirectories(root);try(var in=f.getInputStream()){Files.copy(in,p);}
            long boyut=Files.size(p);if(boyut<16||boyut>100_000_000)throw hata(HttpStatus.BAD_REQUEST,"Gecersiz boyut.");
            BigDecimal sure=sure(p);return new Video(ad,boyut,sure);
        }catch(IOException e){sil(ad);throw hata(HttpStatus.BAD_REQUEST,"Video okunamadi.");}catch(RuntimeException e){sil(ad);throw e;}
    }
    private BigDecimal sure(Path p)throws IOException{
        try(var r=new RandomAccessFile(p.toFile(),"r")){
            boolean ftyp=false,mdat=false;BigDecimal d=null;
            long pos=0;while(pos+8<=r.length()){
                r.seek(pos);long len=Integer.toUnsignedLong(r.readInt());String tag=tag(r);int header=8;if(len==1){len=r.readLong();header=16;}else if(len==0)len=r.length()-pos;
                if(len<header||len>r.length()-pos)throw hata(HttpStatus.BAD_REQUEST,"Gecersiz MP4 kutusu.");
                if(tag.equals("ftyp"))ftyp=true;if(tag.equals("mdat")&&len>header)mdat=true;
                if(tag.equals("moov")){
                    long q=pos+header,end=pos+len;while(q+8<=end){r.seek(q);long l=Integer.toUnsignedLong(r.readInt());String t=tag(r);int h=8;if(l==1){l=r.readLong();h=16;}else if(l==0)l=end-q;if(l<h||l>end-q)break;
                        if(t.equals("mvhd")&&l>=h+20){int v=r.readUnsignedByte();r.skipBytes(3);long scale,duration;if(v==0){r.skipBytes(8);scale=Integer.toUnsignedLong(r.readInt());duration=Integer.toUnsignedLong(r.readInt());}else if(v==1&&l>=h+32){r.skipBytes(16);scale=Integer.toUnsignedLong(r.readInt());duration=r.readLong();}else break;
                            if(scale>0&&duration>0){BigDecimal raw=BigDecimal.valueOf(duration).divide(BigDecimal.valueOf(scale),8,RoundingMode.HALF_UP);if(raw.compareTo(BigDecimal.valueOf(5))>=0&&raw.compareTo(BigDecimal.valueOf(60))<=0)d=raw.setScale(2,RoundingMode.HALF_UP);}
                        }q+=l;
                    }
                }pos+=len;
            }
            if(!ftyp||!mdat||d==null)throw hata(HttpStatus.BAD_REQUEST,"Gecerli 5-60 saniyelik MP4 gerekli.");return d;
        }
    }
    private String tag(RandomAccessFile r)throws IOException{byte[] b=new byte[4];r.readFully(b);return new String(b,java.nio.charset.StandardCharsets.US_ASCII);}
    public FileSystemResource oku(String ad){Path p=yol(ad);if(!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS))throw hata(HttpStatus.NOT_FOUND,"Video bulunamadi.");return new FileSystemResource(p);}
    public void sil(String ad){try{Files.deleteIfExists(yol(ad));}catch(IOException e){org.slf4j.LoggerFactory.getLogger(getClass()).warn("Video temizlenemedi",e);}}
}
