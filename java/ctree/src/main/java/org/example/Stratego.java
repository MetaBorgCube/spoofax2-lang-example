package org.example;

import jakarta.annotation.Nullable;
import mb.stratego.build.strincr.data.ConstructorSignature;
import org.spoofax.interpreter.terms.IStrategoAppl;
import org.spoofax.interpreter.terms.IStrategoInt;
import org.spoofax.interpreter.terms.IStrategoList;
import org.spoofax.interpreter.terms.IStrategoString;
import org.spoofax.interpreter.terms.IStrategoTerm;
import org.spoofax.interpreter.terms.IStrategoTuple;
import org.spoofax.interpreter.terms.ITermFactory;
import org.spoofax.jsglr.client.imploder.ImploderOriginTermFactory;
import org.spoofax.terms.AbstractTermFactory;
import org.spoofax.terms.StrategoArrayList;
import org.spoofax.terms.StrategoString;
import org.spoofax.terms.TermFactory;
import org.spoofax.terms.util.B;
import org.spoofax.terms.util.StringUtils;
import org.spoofax.terms.util.TermUtils;
import org.strategoxt.lang.Context;
import org.strategoxt.lang.StrategoException;
import stratego.lang.trans.debug_show_java_$O4_0_0;
import stratego.lang.trans.stratego2_mk_cong_def_generate_0_0;
import stratego.lang.trans.trans;
import stratego.lang.trans.translate_core_0_2;

import java.util.ArrayList;
import java.util.Collection;

public class Stratego {
    /**
     * Desugars a Stratego AST into Stratego Core (aka CTree).
     */
    static IStrategoTerm desugar(IStrategoTerm strategoSugarAST, String path) {
        // Initialise the Stratego code. The custom context is to pass in the special term factory that can do origin tracking.
        final Context c = trans.init(new Context(new ImploderOriginTermFactory(new TermFactory())));
        final ITermFactory tf = c.getFactory();

        return translate_core_0_2.instance.invoke(c, strategoSugarAST, tf.makeString(path), tf.makeInt(2));
    }

    /**
     * Compiles a stratego AST to a Java string. Mostly uses a built-in from Stratego2 for this, but also puts in the
     *  congruences manually as normally the incremental compiler takes care of compiling those.
     */
    static String compileStratego(IStrategoTerm strategoSugarAST, String path) {
        // Initialise the Stratego code. The custom context is to pass in the special term factory that can do origin tracking.
        final Context c = trans.init(new Context(new ImploderOriginTermFactory(new TermFactory())));
        final ITermFactory tf = c.getFactory();

        final ArrayList<IStrategoTerm> congs = getCongruenceASTs(c, strategoSugarAST);
        strategoSugarAST = insertSDefTs(tf, strategoSugarAST, congs);

        IStrategoTuple pair = (IStrategoTuple) debug_show_java_$O4_0_0.instance.invoke(c, tf.makeTuple(strategoSugarAST, tf.makeTuple(), tf.makeTuple(), tf.makeString(path), tf.makeTuple()));
        if (pair == null) {
            throw new StrategoException("Failed to compile stratego");
        }
        IStrategoList list = (IStrategoList) pair.get(1);
        return ((IStrategoString) list.head()).stringValue();
    }

    /**
     * Finds all constructor decls and generates a congruence for each of them.
     */
    private static ArrayList<IStrategoTerm> getCongruenceASTs(Context c, IStrategoTerm strategoSugarAST) {
        final ArrayList<IStrategoTerm> congASTs = new ArrayList<>();
        IStrategoAppl appl = TermUtils.toAppl(strategoSugarAST);
        assert TermUtils.isAppl(appl, "Module", 2);
        final IStrategoList annoDecls = TermUtils.toListAt(appl, 1);
        for (IStrategoTerm annoDecl : annoDecls) {
            if (TermUtils.isAppl(annoDecl, "Signature", 1)) {
                IStrategoList sDecls = TermUtils.toListAt(annoDecl, 0);
                for (IStrategoTerm sDecl : sDecls) {
                    if (TermUtils.isAppl(sDecl, "Constructors", 1)) {
                        IStrategoList opDecls = TermUtils.toListAt(sDecl, 0);
                        for (IStrategoTerm opDecl : opDecls) {
                            congASTs.add(stratego2_mk_cong_def_generate_0_0.instance.invoke(c, constructorSignatureFromTerm(opDecl)));
                        }
                    }
                }
            }
        }
        return congASTs;
    }

    /**
     * Adds a list of sdefts to an AST by wrapping them in a `Strategies` application and stuffing them at the end of the module's decls.
     */
    private static IStrategoTerm insertSDefTs(ITermFactory tf, IStrategoTerm strategoSugarAST, Collection<IStrategoTerm> sdefts) {
        IStrategoAppl appl = TermUtils.toAppl(strategoSugarAST);
        assert TermUtils.isAppl(appl, "Module", 2);
        final IStrategoList annoDecls = TermUtils.toListAt(appl, 1);
        final ArrayList<IStrategoTerm> mutableAnnoDecls = new ArrayList<>(annoDecls.size() + 1);
        for (IStrategoTerm annoDecl : annoDecls) {
            mutableAnnoDecls.add(annoDecl);
        }
        mutableAnnoDecls.add(tf.makeAppl("Strategies", tf.makeList(sdefts)));
        IStrategoList annoDecls2 = (IStrategoList) tf.replaceTerm(StrategoArrayList.fromCollection(mutableAnnoDecls), annoDecls);
        return tf.replaceAppl(appl.getConstructor(), new IStrategoTerm[]{appl.getSubterm(0), annoDecls2}, appl);
    }

    /**
     * Copied from {@link ConstructorSignature#fromTerm(IStrategoTerm)}, also handles Stratego 2 `OpFunType` type.
     */
    private static @Nullable ConstructorSignature constructorSignatureFromTerm(IStrategoTerm consDef) {
        if(!TermUtils.isAppl(consDef)) {
            return null;
        }
        final IStrategoString name;
        switch(TermUtils.toAppl(consDef).getName()) {
            case "OpDeclQ":
                // fall-through
            case "ExtOpDeclQ":
                // fall-through
                final String escapedNameString = StringUtils
                        .escape(TermUtils.toStringAt(consDef, 0).stringValue());
                name = new StrategoString(escapedNameString, AbstractTermFactory.EMPTY_LIST);
                AbstractTermFactory.staticCopyAttachments(consDef.getSubterm(0), name);
                break;
            case "OpDecl":
                // fall-through
            case "ExtOpDecl":
                name = TermUtils.toStringAt(consDef, 0);
                break;
            case "OpDeclInj":
                // fall-through
            case "ExtOpDeclInj":
                // fall-through
            default:
                return null;
        }

        final IStrategoAppl type = TermUtils.toApplAt(consDef, 1);
        final IStrategoInt arity;

        switch(type.getName()) {
            case "ConstType":
                arity = B.integer(0);
                break;
            case "OpFunType":
                // fall-through
            case "FunType":
                arity = B.integer(TermUtils.toListAt(type, 0).size());
                break;
            default:
                return null;
        }

        return new ConstructorSignature(name, arity);
    }
}
