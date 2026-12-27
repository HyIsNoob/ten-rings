package dev.tenrings;

import java.nio.file.*;
import java.io.IOException;
import java.util.Properties;

final class Settings {
    private static final Path file=Path.of("config","tenrings-client.properties");
    private static final Properties options=new Properties();
    static boolean film,nearby;
    static float volume;
    static void init(){
        if(Files.isRegularFile(file))try(var reader=Files.newBufferedReader(file)){options.load(reader);}
        catch(IOException|IllegalArgumentException err){warn(err);}
        film=Boolean.parseBoolean(options.getProperty("cutscene","true"));
        nearby=Boolean.parseBoolean(options.getProperty("nearbyEffects","true"));
        try{volume=Float.parseFloat(options.getProperty("effectVolume","0.74"));}
        catch(NumberFormatException err){volume=.74f;}
        volume=Float.isFinite(volume)?Math.max(0,Math.min(1,volume)):.74f;
        if(!Files.exists(file))save();
    }
    static void save(){
        options.setProperty("cutscene",""+film);
        options.setProperty("nearbyEffects",""+nearby);
        options.setProperty("effectVolume",""+volume);
        try{
            Files.createDirectories(file.getParent());
            try(var writer=Files.newBufferedWriter(file)){options.store(writer,"Ten Rings");}
        }catch(IOException err){warn(err);}
    }
    private static void warn(Exception e){com.mojang.logging.LogUtils.getLogger().warn("Ten Rings client settings",e);}
}
