package net.rubygrapefruit.scripto.cli

import net.rubygrapefruit.cli.Runnable
import net.rubygrapefruit.cli.app.appMain
import net.rubygrapefruit.cli.files.inputFile
import net.rubygrapefruit.cli.files.outputDirectory
import net.rubygrapefruit.cli.parser.*
import net.rubygrapefruit.file.Directory
import net.rubygrapefruit.file.RegularFile
import net.rubygrapefruit.script.interpreter.Interpreter
import net.rubygrapefruit.script.interpreter.StdOut
import net.rubygrapefruit.scripto.bash.BashGenerator
import net.rubygrapefruit.scripto.c.CGenerator
import net.rubygrapefruit.scripto.c.compile.CCompiler
import net.rubygrapefruit.scripto.compiler.Compiler
import net.rubygrapefruit.scripto.ir.TargetRuntime
import net.rubygrapefruit.scripto.jvm.JvmGenerator
import net.rubygrapefruit.scripto.node.NodeGenerator
import net.rubygrapefruit.scripto.powershell.PowershellGenerator

fun main(args: Array<String>) = appMain(args) {
    app(
        "scripto",
        oneOf(compileAction(), runAction()),
        summary = "Scripto compiler"
    )
}

private fun compileAction(): Parser<Runnable> {
    return action(
        command("compile"),
        positional("source", inputFile(), summary = "File to compile"),
        option("out", outputDirectory(), summary = "Directory to generate outputs to").required(),
        summary = "Compile source file"
    ) { _, source, out ->
        compile(source, out)
    }
}

fun compile(sourceFile: RegularFile, outputDir: Directory) {
    val bashGenerator = BashGenerator()
    val powershellGenerator = PowershellGenerator()
    val cGenerator = CGenerator()
    val jvmGenerator = JvmGenerator()
    val nodeGenerator = NodeGenerator()

    val compiler = Compiler()
    val program = compiler.compile(sourceFile, bashGenerator).get()

    outputDir.createDirectories()

    bashGenerator.generate(program, outputDir)
    powershellGenerator.generate(program, outputDir)
    nodeGenerator.generate(program, outputDir)

    val cSourceFile = cGenerator.generate(program, outputDir)
    val cCompiler = CCompiler()
    cCompiler.compile(cSourceFile, outputDir.file(program.snakeCaseName))

    jvmGenerator.generate(program, outputDir)
}

private fun runAction(): Parser<Runnable> {
    return action(
        command("run"),
        positional("source", inputFile(), summary = "File to run"),
        anything("args", summary = "Arguments to file").zeroOrMore(),
        summary = "Run source file"
    ) { _, sourceFile, args ->
        run(sourceFile, args)
    }
}

private fun run(sourceFile: RegularFile, args: List<String>) {
    val compiler = Compiler()
    val program = compiler.compile(sourceFile, TargetRuntime.NoOp).get()

    val interpreter = Interpreter()
    interpreter.run(program, args, StdOut.Default)
}
