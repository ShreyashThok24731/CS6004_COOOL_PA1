import java.util.Map;
import soot.SceneTransformer;
import soot.*;
import soot.util.Chain;
import java.util.*; 

public class SampleSceneTransform extends SceneTransformer {
        

    /**
     * This method is invoked by Soot once the entire program has been loaded.
     * Implement your analysis logic here to iterate over all application classes
     * and print the required information in the specified format.
     */
    @Override
    protected void internalTransform(String phaseName, Map<String, String> options) {
        Chain<SootClass> chain = Scene.v().getApplicationClasses();
        List<SootClass> myClasses = new ArrayList<>(chain);
        Collections.sort(myClasses, new Comparator<SootClass>(){
            @Override
            public int compare(SootClass c1, SootClass c2) {
                return c1.getName().compareTo(c2.getName());
            }
        });
        for (SootClass curr : myClasses) {
            if(curr.isInterface() || curr.isAbstract()) continue;
            System.out.println("CLASS " + curr.getName());
            System.out.println("FIELDS");
            List<SootField> field_list = new ArrayList<>() ;
            getAllFields(curr, field_list);
            long obj_sz = 12;
            for(SootField f : field_list){
                System.out.println(f.getDeclaringClass().getName() + "::" + f.getType().toString() + " " + f.getName());
                obj_sz += checkSize(f.getType());
            }
            System.out.println("OBJECT_SIZE " + obj_sz);
            System.out.println("METHODS");
            List<SootMethod> vt_list = constructVTable(curr);
            for(SootMethod m : vt_list){
                if(m.getDeclaringClass().isApplicationClass()){
                    displayMethod(m);
                }
            }
            System.out.println("END_CLASS");
            System.out.println();
        }
    }

    private void getAllFields(SootClass c, List<SootField> res){
        if(c == null) return;
        if(c.hasSuperclass()) {
            getAllFields(c.getSuperclass(), res);
        }
        for(SootField f : c.getFields()) {
            if(!f.isStatic()) {
                res.add(f);
            }
        }
    }

    private int checkSize(Type t) {
        String type = t.toString();
        if(type.equals("byte") || type.equals("boolean")) return 1;
        if(type.equals("short") || type.equals("char")) return 2;
        if(type.equals("int") || type.equals("float")) return 4;
        if(type.equals("long") || type.equals("double")) return 8;
        return 4;
    }

    private List<SootMethod> constructVTable(SootClass c){
        List<SootMethod> vt = new ArrayList<>();
        if(c.hasSuperclass()){
            vt.addAll(constructVTable(c.getSuperclass()));
        }
        for(SootMethod m : c.getMethods()){
            if(m.isConstructor() || m.isStatic()) continue;
            int idx = -1 ;
            for(int i=0; i<vt.size(); i++){
                if(checkOverride(m, vt.get(i))) {
                    idx = i;
                    break;
                }
            }
            if(idx != -1){
                vt.set(idx, m);
            }
            else{
                vt.add(m);
            }
        }
        return vt;
    }

    private boolean checkOverride(SootMethod child, SootMethod parent){
        if(!child.getName().equals(parent.getName())) return false;
        List<Type> c_params = child.getParameterTypes();
        List<Type> p_params = parent.getParameterTypes();
        if(c_params.size() != p_params.size()) return false;
        for(int i=0; i<c_params.size(); i++){
            if(!c_params.get(i).toString().equals(p_params.get(i).toString())){
                return false;
            }
        }
        return true;
    }

    private void displayMethod(SootMethod m){
        StringBuilder str = new StringBuilder();
        str.append(m.getDeclaringClass().getName()).append("::");
        str.append(m.getReturnType().toString()).append(" ");
        str.append(m.getName()).append("(");

        List<Type> args = m.getParameterTypes();
        for(int i=0; i<args.size(); i++){
            str.append(args.get(i).toString());
            if(i < args.size() - 1){
                str.append(", ");
            }
        }
        str.append(")");
        System.out.println(str.toString());
    }
}