import path from 'path';
import { appTasks } from '@ohos/hvigor-ohos-plugin';
import { hvigorCore } from '@ohos/hvigor';

const originalGetProject = hvigorCore.getProject.bind(hvigorCore);

hvigorCore.getProject = () => {
    const project = originalGetProject();
    if (project) {
        return project;
    }
    return {
        getName: () => path.basename(process.cwd()),
        getNodeDir: () => process.cwd(),
        getBuildFilePath: () => path.resolve(process.cwd(), 'hvigorfile.ts')
    } as typeof project;
};

export default {
    system: appTasks,  /* Built-in plugin of Hvigor. It cannot be modified. */
    plugins:[]         /* Custom plugin to extend the functionality of Hvigor. */
}
