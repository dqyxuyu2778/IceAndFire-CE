package com.iafenvoy.iceandfire.compat.dragonlink;

import appeng.api.stacks.*;
import appeng.integration.modules.itemlists.EncodingHelper;
import io.github.lounode.ae2cs.integration.ResonantPatternEncodingTransferHelper;
import java.lang.reflect.Method;
import java.util.*;

/** Test only: exercise the installed encoders' actual selection algorithms, without network packets. */
final class TerminalSelectionCheck {
    private static Method nativeStep(Class<?> owner,String name,Class<?>... params) throws Exception {
        var method=owner.getDeclaredMethod(name,params);
        method.setAccessible(true);
        return method;
    }
    @SuppressWarnings("unchecked")
    static Map<String,List<GenericStack>> collect(ForgePatternTransfer.Plan plan,GenericStack primary) throws Exception {
        var priority=Map.of(primary.what(),100);
        var results=new LinkedHashMap<String,List<GenericStack>>();
        var best=nativeStep(EncodingHelper.class,"findBestIngredient",Map.class,List.class);
        var put=nativeStep(EncodingHelper.class,"addOrMerge",List.class,GenericStack.class);
        var merged=new ArrayList<GenericStack>();
        for(var choices:plan.inputs()) put.invoke(null,merged,best.invoke(null,priority,choices));
        results.put("ae2",merged);
        for(String fn:List.of("mergeIngredients","partiallySplitIngredients","fullySplitIngredients")) {
            var method=nativeStep(ResonantPatternEncodingTransferHelper.class,fn,List.class,Map.class);
            results.put(fn,(List<GenericStack>)method.invoke(null,plan.inputs(),priority));
        }
        return results;
    }
}
