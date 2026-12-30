package sdk;

import java.util.function.*;
import static sdk.UI.*;

public final class Form {
    private final String id,initial;
    private final int limit;
    private final Function<String,String> validate;
    private final Consumer<String> save;
    private String draft,error="",saved;
    private boolean confirming;
    public Form(String id,String initial,int limit,Function<String,String> validate,Consumer<String> save) {
        this.id=id;
        this.limit=limit;
        this.initial=this.draft=this.saved=initial;
        this.validate=validate;
        this.save=save;
    }
    private void edit(String next) { draft=next; error=validate.apply(next); confirming=false; }
    public Box view() {
        return column(new Input(id,draft,limit,this::edit),label(error),
            confirming ? confirm("Enregistrer ?",()->{ save.accept(draft); saved=draft; confirming=false; },()->confirming=false)
            : row(button("Enregistrer",error.isEmpty() && !draft.equals(saved),()->confirming=true).named(id+".save"),
                  button("Annuler",()->edit(saved)).named(id+".cancel"),
                  button("Défaut",()->edit(initial)).named(id+".reset")));
    }
}
