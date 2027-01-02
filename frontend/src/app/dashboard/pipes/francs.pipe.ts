import {Pipe, PipeTransform} from '@angular/core'

@Pipe({
  name: 'francs'
})
export class FrancsPipe implements PipeTransform {
  transform(amount: number, digits: 'short' | 'full' = 'short'): string {
    const isWhole = digits === 'short' && Number.isInteger(amount)
    return `CHF ${isWhole ? String(amount) : amount.toFixed(2)}`
  }
}
