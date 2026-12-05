package com.marsreboot.runtime;

import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;

/** Actual Python and Java simulation, no rendering. */
public final class WaterPuzzleTest {
    private static int checks;
    public static void main(String[] args) throws Exception {
        var runtime=new PythonRuntime(Path.of(System.getProperty("mars.pythonDir"),"python.exe"));
        var result=runtime.execute(PuzzleDefinition.FOUR,PuzzleDefinition.FOUR.reference(),100,new AtomicBoolean(),()->{});
        if(result.status()!=RunCoordinator.Status.SUCCESS || result.scenarios().size()!=2)throw new AssertionError(result);
        int actions=result.scenarios().stream().mapToInt(s->s.result().snapshot().actionCount()).sum();
        int water=result.scenarios().stream().mapToInt(s->s.result().snapshot().waterUsed()).sum();
        if(actions!=10 || water!=4)throw new AssertionError("Expected 5 actions/2 water per scenario");
        for(var scenario:result.scenarios()) {
            var state=scenario.result().snapshot();
            check(state.actionCount()==5 && state.waterUsed()==2 && state.waterRemaining()==0,"per-scenario fresh budget");
            check(state.apiCallCount()==9 && state.dryCells().isEmpty(),"sensor requests, dry targets");
        }
        String hardcode="water()\nmove('east')\nmove('east')\nwater()\nmove('east')";
        var hardcoded=runtime.execute(PuzzleDefinition.FOUR,hardcode,101,new AtomicBoolean(),()->{});
        check(hardcoded.status()==RunCoordinator.Status.INCOMPLETE && hardcoded.scenarios().size()==2,"hardcode fails second scenario");
        check(hardcoded.scenarios().get(0).result().status()==RunCoordinator.Status.SUCCESS,"hardcode passes first scenario only");
        check(hardcoded.message().contains("p4-b"),"failure identifies scenario B");
        var naive=runtime.execute(PuzzleDefinition.FOUR,"for x in range(4):\n    water()\n    if x < 3: move('east')",102,new AtomicBoolean(),()->{});
        check(naive.status()==RunCoordinator.Status.INCOMPLETE && naive.scenarios().size()==1,"wasteful solution fail-fast");
        var partial=runtime.execute(PuzzleDefinition.FOUR,"water()",103,new AtomicBoolean(),()->{});
        check(partial.status()==RunCoordinator.Status.INCOMPLETE && partial.scenarios().size()==1,"partial target fails");
        var error=runtime.execute(PuzzleDefinition.FOUR,PuzzleDefinition.FOUR.reference()+"\n1/0",104,new AtomicBoolean(),()->{});
        check(error.status()==RunCoordinator.Status.ERROR && error.scenarios().size()==1,"error after targets cannot pass");
        String fresh="try:\n    seen += 1\nexcept NameError:\n    seen = 1\nassert seen == 1\n"+PuzzleDefinition.FOUR.reference();
        check(runtime.execute(PuzzleDefinition.FOUR,fresh,105,new AtomicBoolean(),()->{}).status()==RunCoordinator.Status.SUCCESS,"namespace fresh per process");
        var waterOnP1=runtime.execute(PuzzleDefinition.ONE,"water()",106,new AtomicBoolean(),()->{});
        check(waterOnP1.status()==RunCoordinator.Status.ERROR,"water API unavailable on P1");
        check(!waterOnP1.message().contains("pada P4"),"water error message is not hardcoded to P4 only: "+waterOnP1.message());
        var cancelled=new AtomicBoolean();var ready=new java.util.concurrent.atomic.AtomicInteger();
        var stopped=runtime.execute(PuzzleDefinition.FOUR,PuzzleDefinition.FOUR.reference(),107,cancelled,()->{if(ready.incrementAndGet()==2)cancelled.set(true);});
        check(stopped.status()==RunCoordinator.Status.STOPPED && stopped.scenarios().size()==2,"Stop during second process");
        var bounded=new PythonRuntime(Path.of(System.getProperty("mars.pythonDir"),"python.exe"),15000,1000);
        var timeout=bounded.execute(PuzzleDefinition.FOUR,"if not needs_water():\n    while True: pass\n"+PuzzleDefinition.FOUR.reference(),108,new AtomicBoolean(),()->{});
        check(timeout.status()==RunCoordinator.Status.TIMEOUT && timeout.scenarios().size()==2,"timeout second scenario after first passed");
        var flood=runtime.execute(PuzzleDefinition.FOUR,"for i in range(100): print('é' * 100)\n"+PuzzleDefinition.FOUR.reference(),109,new AtomicBoolean(),()->{});
        check(flood.status()==RunCoordinator.Status.SUCCESS && flood.output().getBytes(java.nio.charset.StandardCharsets.UTF_8).length<8300,"combined output remains bounded across scenarios");
        check(flood.scenarios().stream().allMatch(s->s.result().output().isEmpty()),"subresults do not retain duplicate output logs");
        var a=new RuntimeProtocol(5,"p4-a");var b=new RuntimeProtocol(5,"p4-b");
        try{b.decode(a.encode("ready",RuntimeProtocol.object()));throw new AssertionError("cross-scenario frame accepted");}catch(IllegalArgumentException expected){checks++;}
        try(var coordinator=new RunCoordinator(runtime)) {
            check(!coordinator.selectPuzzle(PuzzleDefinition.FOUR),"P4 initially locked");
            for(var p:java.util.List.of(PuzzleDefinition.ONE,PuzzleDefinition.TWO,PuzzleDefinition.THREE)) {
                check(coordinator.selectPuzzle(p),"prior puzzle selection");
                coordinator.run(p.reference());finish(coordinator);
                check(coordinator.view().completed(),"prior puzzle complete");
            }
            check(coordinator.selectPuzzle(PuzzleDefinition.FOUR),"P3 unlocks P4");
            coordinator.run(PuzzleDefinition.FOUR.reference());
            await(()->{coordinator.update(.35f,true);return coordinator.view().scenariosPassed()==1;});
            check(coordinator.view().scenarioNumber()==1 && coordinator.view().snapshot().robot().x()==3
                && coordinator.view().snapshot().dryCells().isEmpty(),"final frame of scenario A is presented before reset to B");
            check(coordinator.view().activeLine()==2,"scenario A ends on its last sensor line");
            await(()->{coordinator.update(.35f,true);return coordinator.view().scenarioNumber()==2;});
            check(!coordinator.view().completed() && coordinator.view().scenariosPassed()==1,"first pass cannot grant progress");
            check(coordinator.view().activeLine()==0,"scenario B starts without an old line");
            check(coordinator.view().snapshot().waterRemaining()==2 && coordinator.view().totalActions()==5,"second replay starts from fresh water");
            coordinator.stop();check(!coordinator.view().completed() && coordinator.view().status()==RunCoordinator.Status.STOPPED,"Stop between replays blocks completion");
            coordinator.reset();check(coordinator.view().scenarioNumber()==1 && coordinator.view().scenariosPassed()==0,"reset all scenario progress");
            coordinator.run(hardcode);finish(coordinator);
            check(!coordinator.view().completed() && coordinator.view().scenariosPassed()==1,"second failure grants no progress");
            coordinator.run(PuzzleDefinition.FOUR.reference());finish(coordinator);
            check(coordinator.view().completed() && coordinator.view().scenariosPassed()==2,"all replays required for completion");
            check(coordinator.view().totalActions()==10 && coordinator.view().totalWaterUsed()==4,"aggregate metrics");
            check(coordinator.selectPuzzle(PuzzleDefinition.FIVE),"P4 unlocks P5");
            check(coordinator.view().scenarioCount()==3,"P5 has three scenarios");
            String hardcodeP5="water()\nmove('east')\nmove('east')\nmove('east')\nwater()";
            var p5Hardcoded=runtime.execute(PuzzleDefinition.FIVE,hardcodeP5,110,new AtomicBoolean(),()->{});
            check(p5Hardcoded.status()==RunCoordinator.Status.INCOMPLETE && p5Hardcoded.scenarios().size()==2,"P5 hardcode fails second scenario");
            check(p5Hardcoded.message().contains("p5-b"),"P5 failure identifies scenario B");
            coordinator.run(hardcodeP5);finish(coordinator);
            check(!coordinator.view().completed() && coordinator.view().scenariosPassed()==1,"P5 hardcode grants no progress");
            String hardcodeP5C="if needs_water():\n    water()\n    move('east')\n    move('east')\n    move('east')\n    water()\nelse:\n    move('east')\n    water()\n    move('east')\n    water()";
            var p5CFail=runtime.execute(PuzzleDefinition.FIVE,hardcodeP5C,111,new AtomicBoolean(),()->{});
            check(p5CFail.status()==RunCoordinator.Status.INCOMPLETE && p5CFail.scenarios().size()==3,"P5 partial-branch fails third scenario");
            check(p5CFail.message().contains("p5-c"),"P5 failure identifies scenario C: "+p5CFail.message());
            coordinator.run(hardcodeP5C);finish(coordinator);
            check(!coordinator.view().completed() && coordinator.view().scenariosPassed()==2,"P5 failure on p5-c grants no progress");
            coordinator.run(PuzzleDefinition.FIVE.reference());finish(coordinator);
            check(coordinator.view().completed() && coordinator.view().scenariosPassed()==3,"P5 completes after all three scenario replays");
            check(coordinator.view().totalActions()==15 && coordinator.view().totalWaterUsed()==6,"P5 aggregate 15 actions / 6 water");

            // --- B1 Akar Kebun (7x5 root map) ---
            check(PuzzleDefinition.B1.code().equals("B1"),"B1 code is B1, never P6");
            check(PuzzleDefinition.B1.columns()==7 && PuzzleDefinition.B1.rows()==5,"B1 is 7x5");
            check(coordinator.selectPuzzle(PuzzleDefinition.B1),"P5 unlocks B1 (temporary until P6)");
            check(coordinator.view().scenarioCount()==2 && coordinator.view().scenarioId().equals("b1-a"),"B1 has two scenarios starting with b1-a");
            check(coordinator.view().snapshot().robot().x()==3 && coordinator.view().snapshot().robot().y()==4,"B1 starts at (3,4)");
            check(PuzzleDefinition.B1.fixture().blocked().size()==21,"B1 has 21 blocked tiles and 14 passable root tiles");

            // Wall bump returns False, stays at (3,4), and costs 1 action each.
            String wallCheck="assert not move('west')\nassert not move('east')\nassert not move('north')\nassert get_pos() == (3, 4)";
            var wallRes=runtime.execute(PuzzleDefinition.B1,wallCheck,112,new AtomicBoolean(),()->{});
            check(wallRes.status()==RunCoordinator.Status.INCOMPLETE && wallRes.scenarios().size()==1,"wall test ends incomplete without error");
            check(wallRes.scenarios().get(0).result().snapshot().actionCount()==3,"each blocked move costs 1 action");

            // Action limit (>36 actions) triggers LIMIT_EXCEEDED.
            String overAction="for i in range(40):\n    move('west')";
            var overActionRes=runtime.execute(PuzzleDefinition.B1,overAction,113,new AtomicBoolean(),()->{});
            check(overActionRes.status()==RunCoordinator.Status.LIMIT_EXCEEDED && overActionRes.scenarios().get(0).result().snapshot().actionCount()==36,"B1 enforces 36 action limit");

            // API call limit with 0 actions triggers LIMIT_EXCEEDED.
            String overApi="for i in range(1100):\n    needs_water()";
            var overApiRes=runtime.execute(PuzzleDefinition.B1,overApi,114,new AtomicBoolean(),()->{});
            check(overApiRes.status()==RunCoordinator.Status.LIMIT_EXCEEDED && overApiRes.scenarios().get(0).result().snapshot().actionCount()==0,"B1 enforces API call limit at 0 actions");

            // Hardcoded b1-a solution passes b1-a, fails b1-b, grants no progress.
            String b1Hardcode="move('south')\nfor i in range(3): move('west')\nwater()\nfor i in range(3): move('east')\nfor i in range(3): move('south')\nwater()";
            var b1HardRes=runtime.execute(PuzzleDefinition.B1,b1Hardcode,115,new AtomicBoolean(),()->{});
            check(b1HardRes.status()==RunCoordinator.Status.INCOMPLETE && b1HardRes.scenarios().size()==2,"B1 hardcode fails b1-b");
            check(b1HardRes.scenarios().get(0).result().status()==RunCoordinator.Status.SUCCESS && b1HardRes.message().contains("b1-b"),"B1 hardcode passes b1-a then fails b1-b");
            coordinator.run(b1Hardcode);finish(coordinator);
            check(!coordinator.view().completed() && coordinator.view().scenariosPassed()==1,"B1 hardcode grants no progress");

            // Watering all 4 tips fails both scenarios (runs out of 2 water).
            String b1WaterAll="def tip(a, b, n):\n    for i in range(n): move(a)\n    water()\n    for i in range(n): move(b)\nmove('south')\ntip('west','east',3)\ntip('east','west',3)\nmove('south')\nmove('south')\ntip('east','west',3)\ntip('south','north',1)";
            var b1AllRes=runtime.execute(PuzzleDefinition.B1,b1WaterAll,116,new AtomicBoolean(),()->{});
            check(b1AllRes.status()==RunCoordinator.Status.INCOMPLETE && b1AllRes.scenarios().size()==1,"B1 watering all tips fails b1-a");

            // while move(...) version passes with 29 actions/scenario (58 total).
            String b1While="def cabang(a, b):\n    n = 0\n    while move(a):\n        n += 1\n    if needs_water():\n        water()\n    for i in range(n):\n        move(b)\nmove('south')\ncabang('west','east')\ncabang('east','west')\nmove('south')\nmove('south')\ncabang('east','west')\ncabang('south','north')";
            var b1WhileRes=runtime.execute(PuzzleDefinition.B1,b1While,117,new AtomicBoolean(),()->{});
            check(b1WhileRes.status()==RunCoordinator.Status.SUCCESS && b1WhileRes.scenarios().size()==2,"B1 while-move passes both scenarios");
            int whileActions=b1WhileRes.scenarios().stream().mapToInt(s->s.result().snapshot().actionCount()).sum();
            check(whileActions==58,"B1 while-move takes 29 actions/scenario (58 total), got "+whileActions);

            // Reference solution passes with 25 actions/scenario (50 total), 4 water total.
            coordinator.run(PuzzleDefinition.B1.reference());finish(coordinator);
            check(coordinator.view().completed() && coordinator.view().scenariosPassed()==2,"B1 reference completes both scenarios");
            check(coordinator.view().totalActions()==50 && coordinator.view().totalWaterUsed()==4,"B1 aggregate 50 actions / 4 water");
        }
        try(var lockedCheck=new RunCoordinator(runtime)) {
            check(!lockedCheck.selectPuzzle(PuzzleDefinition.B1),"B1 locked before P5");
        }
        System.out.println("PASS: "+checks+" P4-P5 & B1 multi-scenario/runtime/progression assertions.");
    }
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);checks++;}
    private static void finish(RunCoordinator coordinator)throws Exception {await(()->{coordinator.update(.35f,true);return coordinator.view().canRun();});}
    private static void await(java.util.function.BooleanSupplier predicate)throws Exception {
        long end=System.nanoTime()+java.util.concurrent.TimeUnit.SECONDS.toNanos(8);
        while(!predicate.getAsBoolean()){if(System.nanoTime()>end)throw new AssertionError("wait timed out");Thread.sleep(5);}
    }
}
