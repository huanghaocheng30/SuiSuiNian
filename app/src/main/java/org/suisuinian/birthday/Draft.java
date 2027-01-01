package org.suisuinian.birthday;

import android.os.Bundle;
import org.json.JSONObject;
import static org.suisuinian.birthday.Birthdays.*;

final class Draft {
    static void save(Bundle out,Person p){
        try{out.putString("draft",Book.person(p).toString());}catch(Exception ignored){}
    }
    static Person restore(Bundle state){
        if(!state.containsKey("draft"))return null;
        try{return Book.read(new JSONObject(state.getString("draft")),true);}
        catch(Exception ex){return null;}
    }
}
