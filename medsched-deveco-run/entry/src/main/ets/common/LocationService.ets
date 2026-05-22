import abilityAccessCtrl from '@ohos.abilityAccessCtrl';
import common from '@ohos.app.ability.common';
import geolocation from '@ohos.geolocation';
import rpc from '@ohos.rpc';

export interface GeoPoint {
  latitude: number;
  longitude: number;
}

export class LocationService {
  async locate(context: common.UIAbilityContext): Promise<GeoPoint> {
    await this.requestLocationPermission(context);
    await this.ensureLocationSwitch(context);
    return await this.getCurrentLocation();
  }

  private async requestLocationPermission(context: common.UIAbilityContext): Promise<void> {
    const atManager = abilityAccessCtrl.createAtManager();
    const permission = 'ohos.permission.LOCATION';
    const tokenId = rpc.IPCSkeleton.getCallingTokenId();
    const granted = atManager.checkAccessTokenSync(tokenId, permission) === abilityAccessCtrl.GrantStatus.PERMISSION_GRANTED;
    if (granted) {
      return;
    }

    const result = await atManager.requestPermissionsFromUser(context, [permission]);
    const dialogGranted = result.authResults && result.authResults.length > 0 && result.authResults[0] === 0;
    if (dialogGranted) {
      return;
    }

    try {
      const statuses = await atManager.requestPermissionOnSetting(context, [permission]);
      if (statuses && statuses.length > 0 && statuses[0] === abilityAccessCtrl.GrantStatus.PERMISSION_GRANTED) {
        return;
      }
    } catch (_) {
      // Ignore and show the final actionable error below.
    }

    throw new Error('未授予定位权限，请在弹出的设置页允许位置信息后重试');
  }

  private async ensureLocationSwitch(context: common.UIAbilityContext): Promise<void> {
    const atManager = abilityAccessCtrl.createAtManager();
    try {
      await atManager.requestGlobalSwitch(context, abilityAccessCtrl.SwitchType.LOCATION);
    } catch (_) {
      // Ignore here and let the actual location request report a clearer failure if needed.
    }
  }

  private async getCurrentLocation(): Promise<GeoPoint> {
    return await new Promise<GeoPoint>((resolve, reject) => {
      geolocation.getCurrentLocation((err: Object, location: Object) => {
        const anyErr = err as Record<string, number | string>;
        if (anyErr && anyErr.code && Number(anyErr.code) !== 0) {
          reject(new Error(`定位失败: ${JSON.stringify(err)}`));
          return;
        }
        const anyLoc = location as Record<string, number>;
        if (typeof anyLoc.latitude !== 'number' || typeof anyLoc.longitude !== 'number') {
          reject(new Error('定位结果无效'));
          return;
        }
        resolve({
          latitude: anyLoc.latitude,
          longitude: anyLoc.longitude
        });
      });
    });
  }
}
