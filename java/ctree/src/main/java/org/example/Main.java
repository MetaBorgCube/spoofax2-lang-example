package org.example;

import org.metaborg.parsetable.ParseTableReadException;
import org.spoofax.interpreter.terms.IStrategoTerm;

import java.io.IOException;
import java.nio.file.Path;

public class Main {
    public static void main(String[] args) throws IOException, ParseTableReadException {
        if (args.length != 1) {
            System.out.println("USAGE: provide 1 input file as argument.");
            System.exit(1);
        }

        Path path = Path.of(args[0]);
        // We're giving an "output path" dummy value to the front-end of the compiler
        Path ctreePath = path.resolveSibling(path.getFileName().toString().replace(".str", ".ctree"));
        IStrategoTerm strategoSugarAST = Parser.parse(path);
        System.out.println(strategoSugarAST);

        IStrategoTerm ctreeAST = Stratego.desugar(strategoSugarAST, ctreePath.toString());
        System.out.println(ctreeAST);

        String javaResult = Stratego.compileStratego(strategoSugarAST, ctreePath.toString());
        System.out.println(javaResult);
    }

}
